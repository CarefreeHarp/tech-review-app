const {
    onDocumentUpdated,
    onDocumentCreated,
    onDocumentWritten,
} = require("firebase-functions/v2/firestore");
const logger = require("firebase-functions/logger");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onCall, onRequest, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { createSuperlikePayments } = require("./superlikePayments");
const admin = require("firebase-admin");
const { createAccountDeletionController } = require("./accountDeletionController");
const {
    readConfig,
    computeUserReliability,
    computeReviewReliability
} = require("./reliability");

admin.initializeApp();

const firestore = admin.firestore();
const wompiIntegrity = defineSecret("WOMPI_SANDBOX_INTEGRITY");
const wompiEvents = defineSecret("WOMPI_SANDBOX_EVENTS");
const wompiPrivateKey = defineSecret("WOMPI_SANDBOX_PRIVATE_KEY");
const superlikePayments = createSuperlikePayments({
    firestore,
    integritySecret: () => wompiIntegrity.value(),
    eventsSecret: () => wompiEvents.value(),
    privateKey: () => wompiPrivateKey.value(),
    publicKey: "pub_test_h7orQqYewWYv5TuGyHMUHXPtYWFHrYv2"
});

/** Prepara una compra de prueba sin exponer el secreto de integridad. */
exports.prepareSuperlikePurchase = onCall(
    { secrets: [wompiIntegrity] },
    (request) => superlikePayments.prepare(request.auth?.uid, request.data?.packageId)
);

/** Confirma el evento con Wompi antes de modificar el saldo. */
exports.receiveWompiSandboxEvent = onRequest(
    { secrets: [wompiEvents, wompiPrivateKey] },
    async (request, response) => {
        if (request.method !== "POST") {
            response.status(405).send("Método no permitido");
            return;
        }
        try {
            await superlikePayments.processEvent(request.body);
            response.status(200).send("Recibido");
        } catch (error) {
            logger.error("No se pudo procesar el evento de Wompi", error);
            response.status(500).send("No se pudo procesar el evento");
        }
    }
);

/** Consume un super like en una operación atómica. */
exports.giveSuperlike = onCall(
    (request) => superlikePayments.give(request.auth?.uid, request.data?.reviewId)
);

/** Envía al dispositivo el aviso persistido al acreditar el paquete. */
exports.sendSuperlikePurchaseNotification = onDocumentCreated(
    "notifications/{notificationId}",
    async (event) => {
        const notification = event.data?.data();
        if (notification?.type !== "superlike_purchase") return;
        const user = await firestore.collection("users").doc(String(notification.user_id)).get();
        const token = user.get("fcm_token");
        if (!token) return;
        try {
            await admin.messaging().send({
                token,
                notification: {
                    title: "DiviciS recargados",
                    body: "Has recibido DiviciS en tu cuenta, ¡disfrútalos!"
                }
            });
        } catch (error) {
            logger.error("No se pudo enviar la notificación de recarga", error);
        }
    }
);
const accountDeletion = createAccountDeletionController({
    admin,
    firestore,
    bucket: admin.storage().bucket()
});

/** Recibe la solicitud desde la sesión activa y conserva el progreso si alguna etapa falla. */
exports.requestAccountDeletion = onCall(
    { timeoutSeconds: 540 },
    async (request) => {
        const uid = request.auth?.uid;
        if (!uid) throw new HttpsError("unauthenticated", "Inicia sesión para eliminar tu cuenta.");
        let processRef;
        try {
            processRef = await accountDeletion.prepare(uid);
        } catch (error) {
            logger.error("No se pudo preparar la eliminación", error);
            throw new HttpsError("internal", "No se pudo preparar la eliminación de la cuenta.");
        }
        try {
            await accountDeletion.run(processRef);
        } catch (error) {
            // El registro permite retomar la etapa sin exigir que la sesión siga abierta.
            logger.error("La eliminación quedó pendiente", error);
        }
        return { accepted: true };
    }
);

/** Reanuda procesos fallidos o interrumpidos todos los días a medianoche en Colombia. */
exports.retryAccountDeletions = onSchedule(
    {
        schedule: "0 0 * * *",
        timeZone: "America/Bogota",
        timeoutSeconds: 540
    },
    async () => {
        const snapshot = await accountDeletion.processes.get();
        for (const document of snapshot.docs) {
            try {
                await accountDeletion.run(document.ref);
            } catch (error) {
                logger.error("No se pudo reanudar una eliminación", error);
            }
        }
    }
);

/**
 * Esta función se ejecuta todos los días a medianoche, hora de Bogotá. Busca reseñas que
 * cumplieron 24 horas y les quita únicamente el campo location: la reseña y su contenido
 * permanecen disponibles para el perfil y las demás pantallas de la aplicación.
 *
 * Como la función solo se ejecuta una vez al día, una ubicación puede permanecer guardada
 * cerca de 48 horas, o más si alguna ejecución falla. Por eso, para mostrar el mapa, la
 * aplicación consulta aparte solo las reseñas de las últimas 24 horas.
 */
exports.removeExpiredReviewLocations = onSchedule(
    {
        schedule: "0 0 * * *",
        timeZone: "America/Bogota"
    },
    async () => {
        // Por ejemplo, si se ejecuta hoy a medianoche, el límite es ayer a medianoche.
        const cutoff = admin.firestore.Timestamp.fromMillis(
            Date.now() - 24 * 60 * 60 * 1000
        );
        // Firestore solo incluye documentos que contienen los campos usados para ordenar.
        // Por eso, ordenar por location evita volver a encontrar reseñas ya limpiadas o que
        // nunca tuvieron ubicación. El orden y la fecha necesitan el índice de Firestore.
        const query = firestore.collection("reviews")
            .where(
                "created_at",
                "<=",
                cutoff
            )
            .orderBy("created_at")
            .orderBy("location")
            .limit(400);

        // Se limpian hasta 400 reseñas por grupo, para no intentar escribirlas todas a la vez.
        // Después se consulta otro grupo y se repite hasta que no queden ubicaciones vencidas.
        while (true) {
            const snapshot = await query.get();
            if (snapshot.empty) return;
            const batch = firestore.batch();
            snapshot.docs.forEach((document) => {
                batch.update(
                    document.ref,
                    {
                        location: admin.firestore.FieldValue.delete()
                    }
                );
            });
            // Al guardar los cambios, esas reseñas dejan de aparecer en la siguiente consulta
            // porque ya no tienen location. Sus demás campos y documentos se conservan.
            await batch.commit();
        }
    }
);

/**
 * Envía una notificación push al autor de una reseña cuando otro usuario le da like.
 *
 * Se dispara al crearse reviews/{reviewId}/likes/{userId}. La app crea ese documento en la misma
 * transacción que incrementa likes_count y guarda el registro en notifications; esta función solo
 * entrega el aviso al dispositivo del autor mediante Firebase Cloud Messaging.
 */
exports.sendReviewLikeNotification = onDocumentCreated(
    "reviews/{reviewId}/likes/{userId}",
    async (event) => {

        // La migración de una reacción anónima no representa una interacción nueva.
        if (event.data.get("user_id") == null) return;

        // 1. Obtiene los IDs desde la ruta del documento que activó la función.
        const reviewId = event.params.reviewId;
        const likerId = event.params.userId;

        // 2. Consulta la reseña para conocer a su autor, que es quien recibe la notificación.
        const reviewDoc = await firestore.collection("reviews").doc(reviewId).get();
        if (!reviewDoc.exists) {
            logger.warn(
                "La reseña del like ya no existe",
                {
                    reviewId,
                    likerId
                }
            );
            return;
        }
        const review = reviewDoc.data();
        if (review.user_id == null) return;
        const authorId = String(review.user_id);

        // 3. Igual que la app, no se notifica al autor por los likes que da a sus propias reseñas.
        if (authorId === likerId) {
            return;
        }

        // 4. Consulta al autor (destinatario), a quien dio el like y el artículo reseñado.
        const [authorDoc, likerDoc, articleDoc] = await Promise.all([
            firestore.collection("users").doc(authorId).get(),
            firestore.collection("users").doc(likerId).get(),
            firestore.collection("articles").doc(String(review.article_id)).get(),
        ]);
        // La app guarda fcm_token al registrarse, al iniciar sesión o cuando FCM renueva el token.
        const fcmToken = authorDoc.get("fcm_token");

        // 5. Sin token, el autor no tiene un dispositivo con sesión iniciada al que avisar.
        if (!fcmToken) {
            logger.info(
                "El autor no tiene un token FCM registrado",
                {
                    authorId,
                    reviewId
                }
            );
            return;
        }

        // 6. Construye el mensaje con el nombre real de quien dio like y el artículo reseñado.
        const likerName = likerDoc.get("username");
        const actorDisplayName = notificationActorName(likerName);
        const articleName = articleDoc.get("name");
        const message = {
            token: fcmToken,
            notification: {
                title: "Nuevo me gusta",
                body: articleName ?
                    `${actorDisplayName} le dio me gusta a tu reseña de ${articleName}` :
                    `${actorDisplayName} le dio me gusta a tu reseña`,
            },
        };

        try {
            // 7. Usa el SDK de Admin de Firebase para entregar la notificación al dispositivo del autor.
            await admin.messaging().send(message);
            logger.log(
                "Notificación de like enviada",
                {
                    reviewId,
                    likerId,
                    authorId
                }
            );
        } catch (error) {
            logger.error(
                "Error al enviar la notificación de like",
                error
            );
        }
    }
);

/**
 * Envía una notificación push al autor de una reseña cuando otro usuario le da dislike.
 *
 * Funciona igual que sendReviewLikeNotification: la app crea reviews/{reviewId}/dislikes/{userId},
 * el contador y el registro en notifications en una transacción, y esta función solo entrega el
 * aviso al dispositivo del autor mediante Firebase Cloud Messaging.
 */
exports.sendReviewDislikeNotification = onDocumentCreated(
    "reviews/{reviewId}/dislikes/{userId}",
    async (event) => {

        // Las reacciones conservadas tras eliminar la cuenta no generan avisos.
        if (event.data.get("user_id") == null) return;

        // 1. Obtiene los IDs desde la ruta del documento que activó la función.
        const reviewId = event.params.reviewId;
        const dislikerId = event.params.userId;

        // 2. Consulta la reseña para conocer a su autor, que es quien recibe la notificación.
        const reviewDoc = await firestore.collection("reviews").doc(reviewId).get();
        if (!reviewDoc.exists) {
            logger.warn(
                "La reseña del dislike ya no existe",
                {
                    reviewId,
                    dislikerId
                }
            );
            return;
        }
        const review = reviewDoc.data();
        if (review.user_id == null) return;
        const authorId = String(review.user_id);

        // 3. Igual que la app, no se notifica al autor por los dislikes que da a sus propias reseñas.
        if (authorId === dislikerId) {
            return;
        }

        // 4. Consulta al autor (destinatario), a quien dio el dislike y el artículo reseñado.
        const [authorDoc, dislikerDoc, articleDoc] = await Promise.all([
            firestore.collection("users").doc(authorId).get(),
            firestore.collection("users").doc(dislikerId).get(),
            firestore.collection("articles").doc(String(review.article_id)).get(),
        ]);
        const fcmToken = authorDoc.get("fcm_token");

        // 5. Sin token, el autor no tiene un dispositivo con sesión iniciada al que avisar.
        if (!fcmToken) {
            logger.info(
                "El autor no tiene un token FCM registrado",
                {
                    authorId,
                    reviewId
                }
            );
            return;
        }

        // 6. Construye el mensaje con el nombre real de quien dio dislike y el artículo reseñado.
        const actorDisplayName = notificationActorName(dislikerDoc.get("username"));
        const articleName = articleDoc.get("name");
        const message = {
            token: fcmToken,
            notification: {
                title: "Nuevo no me gusta",
                body: articleName ?
                    `${actorDisplayName} le dio no me gusta a tu reseña de ${articleName}` :
                    `${actorDisplayName} le dio no me gusta a tu reseña`,
            },
        };

        try {
            // 7. Usa el SDK de Admin de Firebase para entregar la notificación al dispositivo del autor.
            await admin.messaging().send(message);
            logger.log(
                "Notificación de dislike enviada",
                {
                    reviewId,
                    dislikerId,
                    authorId
                }
            );
        } catch (error) {
            logger.error(
                "Error al enviar la notificación de dislike",
                error
            );
        }
    }
);

/**
 * Avisa por FCM al usuario seguido; Android ya creó la relación y la notificación en su transacción.
 * Solo observa el lado follows para no enviar dos avisos por la misma relación duplicada.
 */
exports.sendFollowNotification = onDocumentCreated(
    "users/{userId}/follows/{followedId}",
    async (event) => {
        const {
            userId,
            followedId
        } = event.params;
        if (userId === followedId) return;
        const [relation, actor, recipient] = await Promise.all([
            event.data.ref.get(),
            firestore.collection("users").doc(userId).get(),
            firestore.collection("users").doc(followedId).get(),
        ]);
        // Un evento retrasado de un seguimiento retirado o reemplazado no debe producir un aviso nuevo.
        if (!relation.exists || !relation.createTime.isEqual(event.data.createTime)) return;
        const token = recipient.get("fcm_token");
        if (!token) {
            logger.info(
                "El usuario seguido no tiene un token FCM registrado",
                {
                    userId,
                    followedId
                }
            );
            return;
        }
        const username = actor.get("username");
        try {
            await admin.messaging().send({
                token,
                notification: {
                    title: "Nuevo seguidor",
                    body: `${notificationActorName(username)} empezó a seguirte`,
                },
            });
            logger.log(
                "Notificación de seguimiento enviada",
                {
                    userId,
                    followedId
                }
            );
        } catch (error) {
            logger.error(
                "Error al enviar la notificación de seguimiento",
                error
            );
        }
    }
);

/** Entrega el aviso del like de comentario; el cliente ya guardó el registro y el contador juntos. */
exports.sendCommentLikeNotification = onDocumentCreated(
    "reviews/{reviewId}/comments/{commentId}/likes/{userId}",
    async (event) => {
        if (event.data.get("user_id") == null) return;
        const {
            reviewId,
            commentId,
            userId
        } = event.params;
        const reviewRef = firestore.collection("reviews").doc(reviewId);
        const commentRef = reviewRef.collection("comments").doc(commentId);
        const [review, comment, like] = await Promise.all([reviewRef.get(), commentRef.get(), event.data.ref.get()]);
        if (!review.exists || !comment.exists || !like.exists ||
            !like.createTime.isEqual(event.data.createTime) || !review.get("is_active") || !comment.get("is_active")) return;
        if (comment.get("user_id") == null) return;
        const authorId = String(comment.get("user_id"));
        if (authorId === userId) return;
        const [recipient, actor] = await Promise.all([
            firestore.collection("users").doc(authorId).get(), firestore.collection("users").doc(userId).get(),
        ]);
        const token = recipient.get("fcm_token");
        if (!token) return;
        const username = actor.get("username");
        try {
            await admin.messaging().send({
                token,
                notification: {
                    title: "Nuevo me gusta",
                    body: `${notificationActorName(username)} le dio me gusta a tu comentario`,
                },
            });
            logger.log(
                "Notificación de like de comentario enviada",
                {
                    reviewId,
                    commentId,
                    userId,
                    authorId
                }
            );
        } catch (error) {
            logger.error(
                "Error al enviar la notificación de like de comentario",
                error
            );
        }
    }
);

/**
 * Avisa por FCM cuando se publica un comentario: al autor de la reseña y, si es una respuesta, al autor
 * del comentario respondido. La app ya guardó el comentario, comments_count y los registros en
 * notifications en una transacción; esta función solo entrega los avisos a los dispositivos.
 * Aplica las mismas reglas que la app: nadie se notifica a sí mismo y, si el autor de la reseña es
 * también el del comentario respondido, recibe solo el aviso de respuesta.
 */
exports.sendCommentNotification = onDocumentCreated(
    "reviews/{reviewId}/comments/{commentId}",
    async (event) => {
        const {
            reviewId,
            commentId
        } = event.params;
        const reviewRef = firestore.collection("reviews").doc(reviewId);
        const parentCommentId = event.data.get("parent_comment_id");
        const [reviewDoc, parentDoc] = await Promise.all([
            reviewRef.get(),
            parentCommentId ? reviewRef.collection("comments").doc(String(parentCommentId)).get() : null,
        ]);
        if (!reviewDoc.exists || !reviewDoc.get("is_active")) return;
        const commenterId = String(event.data.get("user_id"));
        const reviewAuthor = reviewDoc.get("user_id");
        const parentAuthor = parentDoc?.exists ? parentDoc.get("user_id") : null;
        const reviewAuthorId = reviewAuthor == null ? null : String(reviewAuthor);
        const parentAuthorId = parentAuthor == null ? null : String(parentAuthor);

        // El comentario ya trae copiado el nombre de su autor, así que no hace falta leer su perfil.
        const actorDisplayName = notificationActorName(event.data.get("user_username"));
        const recipients = [];
        if (parentAuthorId && parentAuthorId !== commenterId) {
            recipients.push({
                userId: parentAuthorId,
                title: "Nueva respuesta",
                body: `${actorDisplayName} respondió a tu comentario`,
            });
        }
        if (reviewAuthorId && reviewAuthorId !== commenterId && reviewAuthorId !== parentAuthorId) {
            const articleDoc = await firestore.collection("articles").doc(String(reviewDoc.get("article_id"))).get();
            const articleName = articleDoc.get("name");
            recipients.push({
                userId: reviewAuthorId,
                title: "Nuevo comentario",
                body: articleName ?
                    `${actorDisplayName} comentó tu reseña de ${articleName}` :
                    `${actorDisplayName} comentó tu reseña`,
            });
        }

        await Promise.all(recipients.map(async ({ userId, title, body }) => {
            const recipientDoc = await firestore.collection("users").doc(userId).get();
            const token = recipientDoc.get("fcm_token");
            if (!token) {
                logger.info(
                    "El destinatario del aviso de comentario no tiene un token FCM registrado",
                    {
                        userId,
                        reviewId
                    }
                );
                return;
            }
            try {
                await admin.messaging().send({
                    token,
                    notification: {
                        title,
                        body
                    },
                });
                logger.log(
                    "Notificación de comentario enviada",
                    {
                        reviewId,
                        commentId,
                        commenterId,
                        userId,
                        title
                    }
                );
            } catch (error) {
                logger.error(
                    "Error al enviar la notificación de comentario",
                    error
                );
            }
        }));
    }
);

/** Usa el alias disponible y conserva el texto de respaldo para actores sin nombre. */
function notificationActorName(username) {
    return username ? `@${username}` : "Alguien";
}

// Firestore permite como máximo 500 escrituras por lote.
const BATCH_LIMIT = 500;

/**
 * Aplica una escritura a cada documento en lotes que respetan el límite de Firestore.
 *
 * @param {Array} documents Documentos obtenidos de una consulta.
 * @param {Function} write Recibe el lote y un documento, y agrega la escritura correspondiente.
 */
async function writeInBatches(
    documents,
    write
) {
    for (let start = 0; start < documents.length; start += BATCH_LIMIT) {
        const batch = firestore.batch();
        documents.slice(
            start,
            start + BATCH_LIMIT
        ).forEach((document) => write(
            batch,
            document
        ));
        await batch.commit();
    }
}

/**
 * Mantiene actualizadas las copias del autor que guarda cada comentario.
 *
 * Los comentarios copian username y profile_image_url de su autor en user_username y
 * user_profile_image_url, y la pantalla de la reseña muestra esas copias; cuando el usuario cambia
 * su nombre o su foto desde Editar perfil, esta función las reemplaza en todos sus comentarios.
 */
exports.syncUserInfoInComments = onDocumentUpdated(
    "users/{userId}",
    async (event) => {

        // 1. Obtiene el ID desde la ruta; en los comentarios user_id se guarda como número.
        const userId = Number(event.params.userId);

        // 2. Obtiene la data antes y después de la modificación.
        const beforeData = event.data.before.data();
        const afterData = event.data.after.data();

        // 3. Solo continúa si cambió alguno de los datos copiados en los comentarios.
        if (beforeData.username === afterData.username &&
            beforeData.profile_image_url === afterData.profile_image_url) {
            return;
        }

        // 4. Trae los comentarios del usuario en todas las reseñas (consulta de grupo de colecciones).
        const comments = await firestore.collectionGroup("comments").where(
            "user_id",
            "==",
            userId
        ).get();

        // 5. Reemplaza las copias en lotes atómicos.
        await writeInBatches(
            comments.docs,
            (
                batch,
                comment
            ) => {
                batch.update(
                    comment.ref,
                    {
                        user_username: afterData.username,
                        user_profile_image_url: afterData.profile_image_url ?? null,
                    }
                );
            }
        );
        logger.log(
            "Copias del usuario actualizadas en sus comentarios",
            {
                userId,
                comments: comments.size
            }
        );
    }
);

/**
 * Retira las referencias a una reseña cuando su autor la elimina.
 *
 * La app elimina reseñas de forma lógica (is_active = false): la reseña, sus likes y sus comentarios
 * se conservan, pero se eliminan los guardados de los usuarios y las notificaciones que apuntan a
 * ella, para que Guardados y Actividad no intenten abrir una reseña retirada.
 */
exports.cleanUpDeletedReview = onDocumentUpdated(
    "reviews/{reviewId}",
    async (event) => {

        // 1. Obtiene el ID desde la ruta; las referencias guardan review_id como número.
        const reviewId = Number(event.params.reviewId);

        // 2. Solo continúa cuando la reseña pasa de activa a retirada.
        const wasActive = event.data.before.get("is_active");
        const isActive = event.data.after.get("is_active");
        if (wasActive !== true || isActive !== false) {
            return;
        }

        // 3. Busca los guardados de todos los usuarios y las notificaciones que apuntan a la reseña.
        const [bookmarks, notifications] = await Promise.all([
            firestore.collectionGroup("review_bookmarks").where(
                "review_id",
                "==",
                reviewId
            ).get(),
            firestore.collection("notifications").where(
                "review_id",
                "==",
                reviewId
            ).get(),
        ]);

        // 4. Elimina ambas referencias; countUserReviewBookmarks recalcula después los contadores de guardados.
        await writeInBatches(
            [...bookmarks.docs, ...notifications.docs],
            (
                batch,
                reference
            ) => {
                batch.delete(reference.ref);
            }
        );
        logger.log(
            "Referencias de la reseña eliminada retiradas",
            {
                reviewId,
                bookmarks: bookmarks.size,
                notifications: notifications.size
            }
        );
    }
);

/**
 * Recalcula el contador de un documento padre con la cantidad real de documentos de su subcolección.
 *
 * Se recuenta en vez de sumar o restar uno: la app ya incrementa likes_count en su propia
 * transacción, así que el recuento no duplica ese cambio y corrige cualquier desfase, venga de la
 * app, de la consola o de otra función.
 *
 * @param {object} event Evento de escritura de un documento de la subcolección.
 * @param {string} counterField Campo del documento padre que guarda la cantidad.
 * @param {object} [options] Con activeOnly, solo cuenta documentos con is_active en true; entonces
 *     una edición que cambia is_active (una eliminación lógica) también recalcula el contador.
 */
async function recountSubcollection(
    event,
    counterField,
    { activeOnly = false } = {}
) {
    const isEdit = event.data.before.exists && event.data.after.exists;
    const activeChanged = isEdit &&
        event.data.before.get("is_active") !== event.data.after.get("is_active");
    // Una edición no cambia la cantidad de documentos, salvo que el conteo dependa de is_active.
    if (isEdit && !(activeOnly && activeChanged)) {
        return;
    }
    const subcollection = (event.data.after.exists ? event.data.after : event.data.before).ref.parent;
    const parentRef = subcollection.parent;

    // La lectura del padre y el conteo ocurren en la misma transacción que la corrección.
    const correctedTotal = await firestore.runTransaction(async (transaction) => {
        const parent = await transaction.get(parentRef);
        // Si el documento padre ya no existe, no hay contador que corregir.
        if (!parent.exists) {
            return null;
        }
        const counted = activeOnly ? subcollection.where("is_active", "==", true) : subcollection;
        const total = (await transaction.get(counted.count())).data().count;
        if (parent.get(counterField) === total) {
            return null;
        }
        transaction.update(
            parentRef,
            { [counterField]: total }
        );
        return total;
    });
    if (correctedTotal !== null) {
        logger.log(
            "Contador corregido",
            {
                path: parentRef.path,
                field: counterField,
                total: correctedTotal
            }
        );
    }
}

// Un trigger por cada subcolección que tiene un contador en su documento padre.
exports.countReviewLikes = onDocumentWritten(
    "reviews/{reviewId}/likes/{userId}",
    (event) => recountSubcollection(
        event,
        "likes_count"
    )
);
exports.countReviewDislikes = onDocumentWritten(
    "reviews/{reviewId}/dislikes/{userId}",
    (event) => recountSubcollection(
        event,
        "dislikes_count"
    )
);
// Los comentarios eliminados se conservan con is_active en false, así que solo se cuentan los activos.
exports.countReviewComments = onDocumentWritten(
    "reviews/{reviewId}/comments/{commentId}",
    (event) => recountSubcollection(
        event,
        "comments_count",
        { activeOnly: true }
    )
);
exports.countCommentLikes = onDocumentWritten(
    "reviews/{reviewId}/comments/{commentId}/likes/{userId}",
    (event) => recountSubcollection(
        event,
        "likes_count"
    )
);
exports.countUserFollowers = onDocumentWritten(
    "users/{userId}/followers/{followerId}",
    (event) => recountSubcollection(
        event,
        "followers_count"
    )
);
exports.countUserFollows = onDocumentWritten(
    "users/{userId}/follows/{followedId}",
    (event) => recountSubcollection(
        event,
        "follows_count"
    )
);
exports.countUserReviewBookmarks = onDocumentWritten(
    "users/{userId}/review_bookmarks/{reviewId}",
    (event) => recountSubcollection(
        event,
        "review_bookmarks_count"
    )
);
exports.countArticleStores = onDocumentWritten(
    "articles/{articleId}/stores/{storeId}",
    (event) => recountSubcollection(
        event,
        "stores_count"
    )
);

/**
 * Iguala el lado opuesto de un seguimiento, que se guarda dos veces: users/{A}/follows/{B} y
 * users/{B}/followers/{A}. Si ambos lados ya coinciden no escribe nada, así que funciona tanto si
 * la app escribe un lado como si escribe los dos.
 *
 * @param {object} event Evento de escritura de uno de los lados.
 * @param {object} mirrorRef Documento del lado opuesto.
 * @param {object} mirrorFields Campos propios del lado opuesto.
 */
async function mirrorFollowRelation(
    event,
    mirrorRef,
    mirrorFields
) {
    // Una edición no crea ni elimina la relación.
    if (event.data.before.exists && event.data.after.exists) {
        return;
    }
    await firestore.runTransaction(async (transaction) => {
        // Se consulta el estado actual: los eventos pueden llegar tarde o fuera de orden.
        const sourceRef = (event.data.after.exists ? event.data.after : event.data.before).ref;
        const source = await transaction.get(sourceRef);
        const mirror = await transaction.get(mirrorRef);
        if (source.exists && !mirror.exists) {
            // Ambos lados conservan la misma fecha de creación.
            transaction.set(
                mirrorRef,
                {
                    ...mirrorFields,
                    created_at: source.get("created_at") ?? admin.firestore.FieldValue.serverTimestamp(),
                }
            );
        } else if (!source.exists && mirror.exists) {
            transaction.delete(mirrorRef);
        }
    });
}

exports.syncFollowsToFollowers = onDocumentWritten(
    "users/{userId}/follows/{followedId}",
    (event) => {
        const {
            userId,
            followedId
        } = event.params;
        const mirrorRef = firestore.collection("users").doc(followedId).collection("followers").doc(userId);
        return mirrorFollowRelation(
            event,
            mirrorRef,
            { follower_id: Number(userId) }
        );
    }
);

exports.syncFollowersToFollows = onDocumentWritten(
    "users/{userId}/followers/{followerId}",
    (event) => {
        const {
            userId,
            followerId
        } = event.params;
        const mirrorRef = firestore.collection("users").doc(followerId).collection("follows").doc(userId);
        return mirrorFollowRelation(
            event,
            mirrorRef,
            { followed_id: Number(userId) }
        );
    }
);

/**
 * Mantiene el nombre de la categoría que cada artículo copia en category_name.
 * La app no edita categorías; los cambios llegan desde la consola de Firebase.
 */
exports.syncCategoryNameInArticles = onDocumentUpdated(
    "categories/{categoryId}",
    async (event) => {

        // 1. Obtiene el ID desde la ruta; en los artículos category_id se guarda como número.
        const categoryId = Number(event.params.categoryId);

        // 2. Solo continúa si cambió el nombre de la categoría.
        const beforeName = event.data.before.get("name");
        const afterName = event.data.after.get("name");
        if (beforeName === afterName) {
            return;
        }

        // 3. Trae los artículos de la categoría y reemplaza la copia del nombre en lotes.
        const articles = await firestore.collection("articles").where(
            "category_id",
            "==",
            categoryId
        ).get();
        await writeInBatches(
            articles.docs,
            (
                batch,
                article
            ) => {
                batch.update(
                    article.ref,
                    { category_name: afterName }
                );
            }
        );
        logger.log(
            "Nombre de la categoría actualizado en sus artículos",
            {
                categoryId,
                articles: articles.size
            }
        );
    }
);

/**
 * Borra las notas de usuarios que ya cumplieron 24 horas (adicional 5).
 *
 * La nota vive en los campos note_text y note_created_at de users/{userId}. La aplicación ya oculta
 * las notas vencidas al mostrarlas; esta función solo limpia los datos una vez por hora para que no
 * queden notas viejas guardadas.
 */
exports.removeExpiredUserNotes = onSchedule(
    {
        schedule: "0 * * * *",
        timeZone: "America/Bogota"
    },
    async () => {
        const cutoff = admin.firestore.Timestamp.fromMillis(
            Date.now() - 24 * 60 * 60 * 1000
        );
        // Solo los usuarios con note_created_at aparecen en la consulta; al borrar el campo dejan
        // de aparecer en la siguiente vuelta, igual que en removeExpiredReviewLocations.
        const query = firestore.collection("users")
            .where(
                "note_created_at",
                "<=",
                cutoff
            )
            .limit(400);
        let removed = 0;
        while (true) {
            const snapshot = await query.get();
            if (snapshot.empty) break;
            const batch = firestore.batch();
            snapshot.docs.forEach((document) => {
                batch.update(
                    document.ref,
                    {
                        note_text: admin.firestore.FieldValue.delete(),
                        note_created_at: admin.firestore.FieldValue.delete()
                    }
                );
            });
            await batch.commit();
            removed += snapshot.size;
        }
        logger.log(
            "Notas vencidas eliminadas",
            { removed }
        );
    }
);

/**
 * Confiabilidad de usuarios y reseñas (adicional 13).
 *
 * Las fórmulas están en reliability.js. Aquí se leen los datos, se calcula y se guardan los campos
 * reliability_* en users/{userId} y en cada reseña activa del usuario. Los pesos y umbrales se
 * pueden cambiar en config/reliability; si el documento no existe se usan los valores por defecto.
 */
async function loadReliabilityConfig() {
    const config = await firestore.collection("config").doc("reliability").get();
    return readConfig(config.exists ? config.data() : undefined);
}

function timestampMs(value) {
    return value && typeof value.toMillis === "function" ? value.toMillis() : null;
}

/**
 * Recalcula la confiabilidad de un usuario y de sus reseñas activas. Solo escribe lo que cambió,
 * así las escrituras de esta función no vuelven a disparar recálculos.
 *
 * @param {number} userId ID numérico del usuario.
 * @param {object} config Resultado de readConfig.
 */
async function recalculateUserReliability(userId, config) {
    const userRef = firestore.collection("users").doc(String(userId));
    const [user, reviews] = await Promise.all([
        userRef.get(),
        firestore.collection("reviews")
            .where("user_id", "==", userId)
            .where("is_active", "==", true)
            .get()
    ]);
    if (!user.exists) return;

    const votes = reviews.docs.map((review) => ({
        likes: review.get("likes_count") || 0,
        dislikes: review.get("dislikes_count") || 0,
        createdAtMs: timestampMs(review.get("created_at"))
    }));
    const result = computeUserReliability({
        reviews: votes,
        accountCreatedAtMs: timestampMs(user.get("created_at")),
        nowMs: Date.now(),
        isVerified: user.get("email_verified") === true,
        isAdmin: user.get("is_admin") === true
    }, config);

    const userChanged = user.get("reliability_score") !== result.score ||
        user.get("reliability_level") !== result.level ||
        user.get("reliability_recency") !== result.recency ||
        user.get("reliability_seniority") !== result.seniority ||
        user.get("reliability_approval") !== result.approval;
    if (userChanged) {
        await userRef.update({
            reliability_score: result.score,
            reliability_level: result.level,
            reliability_recency: result.recency,
            reliability_seniority: result.seniority,
            reliability_approval: result.approval,
            reliability_updated_at: admin.firestore.FieldValue.serverTimestamp()
        });
    }

    // Las reseñas anteriores también cambian cuando cambian la recencia o la antigüedad del autor.
    const changedReviews = [];
    reviews.docs.forEach((review, index) => {
        const reviewResult = computeReviewReliability(
            votes[index],
            result,
            config,
            user.get("email_verified") === true
        );
        if (review.get("reliability_score") !== reviewResult.score ||
            review.get("reliability_level") !== reviewResult.level) {
            changedReviews.push({ review, reviewResult });
        }
    });
    for (let start = 0; start < changedReviews.length; start += BATCH_LIMIT) {
        const batch = firestore.batch();
        changedReviews.slice(start, start + BATCH_LIMIT).forEach(({ review, reviewResult }) => {
            batch.update(review.ref, {
                reliability_score: reviewResult.score,
                reliability_level: reviewResult.level
            });
        });
        await batch.commit();
    }
    return { userChanged, reviewsChanged: changedReviews.length };
}

/** Recalcula todos los usuarios, uno por uno, con la misma configuración. */
async function recalculateAllReliability(reason) {
    const config = await loadReliabilityConfig();
    const users = await firestore.collection("users").select().get();
    let usersChanged = 0;
    let reviewsChanged = 0;
    for (const user of users.docs) {
        const userId = Number(user.id);
        if (!Number.isInteger(userId) || userId <= 0) continue;
        const result = await recalculateUserReliability(userId, config);
        if (result?.userChanged) usersChanged++;
        reviewsChanged += result?.reviewsChanged || 0;
    }
    logger.log(
        "Confiabilidad recalculada",
        { reason, users: users.size, usersChanged, reviewsChanged }
    );
}

/**
 * Recalcula al autor cuando una reseña se crea, se retira o cambian sus likes o dislikes.
 *
 * likes_count y dislikes_count los actualiza la app y los corrigen countReviewLikes y
 * countReviewDislikes, así que basta con escuchar la reseña. Los campos reliability_* que escribe
 * esta función no están en la comparación, por eso no se dispara en bucle.
 */
exports.recalculateReliabilityOnReviewChange = onDocumentWritten(
    "reviews/{reviewId}",
    async (event) => {
        const before = event.data.before;
        const after = event.data.after;
        const fields = ["user_id", "is_active", "likes_count", "dislikes_count"];
        if (before.exists && after.exists &&
            fields.every((field) => before.get(field) === after.get(field))) {
            return;
        }
        const userIds = new Set(
            [before, after]
                .filter((document) => document.exists)
                .map((document) => document.get("user_id"))
                .filter((userId) => Number.isInteger(userId) && userId > 0)
        );
        const config = await loadReliabilityConfig();
        for (const userId of userIds) {
            await recalculateUserReliability(userId, config);
        }
    }
);

/** Recalcula el perfil y sus reseñas cuando cambia la verificación del correo. */
exports.recalculateReliabilityOnVerificationChange = onDocumentWritten(
    "users/{userId}",
    async (event) => {
        const before = event.data.before;
        const after = event.data.after;
        if (!after.exists || (before.exists &&
            (before.get("email_verified") === true) === (after.get("email_verified") === true) &&
            (before.get("is_admin") === true) === (after.get("is_admin") === true))) {
            return;
        }
        const userId = Number(event.params.userId);
        if (!Number.isInteger(userId) || userId <= 0) return;
        const config = await loadReliabilityConfig();
        await recalculateUserReliability(userId, config);
    }
);

/** Cuando se cambian los pesos o umbrales en config/reliability, se recalcula a todos. */
exports.recalculateReliabilityOnConfigChange = onDocumentWritten(
    "config/reliability",
    () => recalculateAllReliability("config")
);

/**
 * La recencia y la antigüedad cambian solas con el paso de los días, así que se recalcula a todos
 * una vez al día, a las 3 a. m. de Bogotá.
 */
exports.recalculateReliabilityDaily = onSchedule(
    {
        schedule: "0 3 * * *",
        timeZone: "America/Bogota"
    },
    () => recalculateAllReliability("daily")
);
