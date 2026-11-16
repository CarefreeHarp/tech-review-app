const { createHash, timingSafeEqual } = require("node:crypto");
const { FieldValue } = require("firebase-admin/firestore");
const { HttpsError } = require("firebase-functions/v2/https");

/** Implementa compras y consumo de super likes mediante operaciones reanudables. */
function createSuperlikePayments({ firestore, integritySecret, eventsSecret, privateKey, publicKey }) {
    const payments = firestore.collection("superlike_payments");
    const users = firestore.collection("users");
    const counters = firestore.collection("counters").doc("next_id");

    /** Busca el perfil asociado a la sesión verificada por Firebase Authentication. */
    async function findProfile(uid) {
        if (!uid) {
            throw new HttpsError("unauthenticated", "Inicia sesión para continuar.");
        }
        const result = await users.where("firebase_uid", "==", uid).limit(2).get();
        if (result.size !== 1) {
            throw new HttpsError("failed-precondition", "No se encontró el perfil.");
        }
        return result.docs[0];
    }

    /** Reserva el identificador y conserva una copia del precio vigente de la compra. */
    async function prepare(uid, packageId) {
        if (typeof packageId !== "string" || !/^\d+$/.test(packageId)) {
            throw new HttpsError("invalid-argument", "Paquete inválido.");
        }
        const profile = await findProfile(uid);
        const packageRef = firestore.collection("superlike_packages").doc(packageId);
        const order = await firestore.runTransaction(async (transaction) => {
            const [pack, sequence, profileSnapshot] = await Promise.all([
                transaction.get(packageRef),
                transaction.get(counters),
                transaction.get(profile.ref)
            ]);
            if (!pack.exists || pack.get("is_active") !== true || !profileSnapshot.exists) {
                throw new HttpsError("failed-precondition", "Paquete o perfil no disponible.");
            }
            const quantity = pack.get("quantity");
            const amount = pack.get("amount_in_cents");
            if (!Number.isSafeInteger(quantity) || quantity <= 0 ||
                !Number.isSafeInteger(amount) || amount <= 0 || pack.get("currency") !== "COP") {
                throw new HttpsError("failed-precondition", "Configuración de paquete inválida.");
            }
            const nextId = sequence.get("next_superlike_payment_id") || 1;
            if (!Number.isSafeInteger(nextId) || nextId <= 0) {
                throw new HttpsError("failed-precondition", "Secuencia de pagos inválida.");
            }
            const paymentRef = payments.doc(String(nextId));
            const existing = await transaction.get(paymentRef);
            if (existing.exists) {
                throw new HttpsError("already-exists", "El identificador de pago ya existe.");
            }
            transaction.set(paymentRef, {
                id: nextId,
                user_id: profileSnapshot.get("id"),
                firebase_uid: uid,
                package_id: packageId,
                quantity,
                amount_in_cents: amount,
                currency: "COP",
                status: "pending",
                credited: false,
                created_at: FieldValue.serverTimestamp()
            });
            transaction.set(counters, {
                next_superlike_payment_id: nextId + 1
            }, { merge: true });
            return { reference: String(nextId), amount };
        });
        // El secreto permanece en el servidor; solo se entrega el hash al checkout.
        const signature = createHash("sha256")
            .update(`${order.reference}${order.amount}COP${integritySecret()}`)
            .digest("hex");
        return {
            reference: order.reference,
            amountInCents: order.amount,
            currency: "COP",
            publicKey,
            signature
        };
    }

    /** Comprueba la firma del evento sin confiar en los datos enviados por el navegador. */
    function verifyEvent(event) {
        const properties = event?.signature?.properties;
        const checksum = event?.signature?.checksum;
        if (event?.environment !== "test" || event?.event !== "transaction.updated" ||
            !Array.isArray(properties) || typeof checksum !== "string" ||
            !properties.includes("transaction.id") || !Number.isInteger(event.timestamp)) {
            return false;
        }
        const values = properties.map((property) => property.split(".").reduce(
            (value, part) => value?.[part],
            event.data
        ));
        if (values.some((value) => value === undefined || value === null || typeof value === "object")) {
            return false;
        }
        const calculated = createHash("sha256")
            .update(`${values.join("")}${event.timestamp}${eventsSecret()}`)
            .digest("hex");
        const actual = Buffer.from(checksum, "hex");
        const expected = Buffer.from(calculated, "hex");
        return actual.length === expected.length && timingSafeEqual(actual, expected);
    }

    /** Acredita una sola vez; compra, saldo y aviso de Activity se confirman juntos. */
    async function processEvent(event) {
        if (!verifyEvent(event)) {
            throw new Error("Firma o entorno de Wompi inválido.");
        }
        const eventTransaction = event.data.transaction;
        // La consulta autenticada confirma también la referencia y la moneda, que pueden no
        // estar incluidas entre las propiedades firmadas del evento recibido.
        const response = await fetch(
            `https://sandbox.wompi.co/v1/transactions/${encodeURIComponent(eventTransaction.id)}`,
            { headers: { Authorization: `Bearer ${privateKey()}` } }
        );
        if (!response.ok) throw new Error("No se pudo consultar la transacción en Wompi.");
        const payment = (await response.json()).data;
        if (!payment || payment.id !== eventTransaction.id ||
            payment.amount_in_cents !== eventTransaction.amount_in_cents) {
            throw new Error("Los datos consultados en Wompi no coinciden con el evento.");
        }
        if (!/^\d+$/.test(String(payment.reference))) {
            throw new Error("Referencia de pago inválida.");
        }
        const ref = payments.doc(String(payment.reference));
        // Si aún no hay secuencia, se empieza después de la notificación existente más alta.
        const latest = await firestore.collection("notifications").orderBy("id", "desc").limit(1).get();
        const notificationSeed = latest.empty ? 1 : latest.docs[0].get("id") + 1;
        return firestore.runTransaction(async (transaction) => {
            const snapshot = await transaction.get(ref);
            if (!snapshot.exists) throw new Error("Pago desconocido.");
            const data = snapshot.data();
            if (data.amount_in_cents !== payment.amount_in_cents || data.currency !== payment.currency) {
                throw new Error("El monto o la moneda no coinciden.");
            }
            if (data.credited) return false;
            const status = String(payment.status || "").toUpperCase();
            if (!["APPROVED", "DECLINED", "ERROR", "VOIDED", "PENDING"].includes(status)) {
                throw new Error("Estado de pago desconocido.");
            }
            if (status !== "APPROVED") {
                transaction.update(ref, {
                    status: status.toLowerCase(),
                    wompi_transaction_id: payment.id,
                    updated_at: FieldValue.serverTimestamp()
                });
                return false;
            }
            // Si la cuenta se eliminó mientras Wompi procesaba el pago, se conserva el
            // resultado anónimo sin intentar recrear el perfil ni acreditar un saldo inexistente.
            if (data.user_id == null || data.firebase_uid == null) {
                transaction.update(ref, {
                    status: "approved",
                    account_deleted: true,
                    wompi_transaction_id: payment.id,
                    updated_at: FieldValue.serverTimestamp()
                });
                return false;
            }
            const profileRef = users.doc(String(data.user_id));
            const [profile, sequence] = await Promise.all([
                transaction.get(profileRef),
                transaction.get(counters)
            ]);
            if (!profile.exists || profile.get("firebase_uid") !== data.firebase_uid) {
                throw new Error("El perfil del pago no está disponible.");
            }
            const nextNotification = sequence.get("next_notification_id") || notificationSeed;
            const notificationRef = firestore.collection("notifications").doc(String(nextNotification));
            const notification = await transaction.get(notificationRef);
            if (notification.exists) throw new Error("Secuencia de notificaciones ocupada.");
            transaction.update(profileRef, {
                superlikes_balance: FieldValue.increment(data.quantity)
            });
            transaction.update(ref, {
                status: "approved",
                credited: true,
                wompi_transaction_id: payment.id,
                updated_at: FieldValue.serverTimestamp()
            });
            transaction.create(notificationRef, {
                id: nextNotification,
                user_id: data.user_id,
                actor_user_id: data.user_id,
                type: "superlike_purchase",
                review_id: null,
                comment_id: null,
                quantity: data.quantity,
                is_read: false,
                created_at: FieldValue.serverTimestamp()
            });
            transaction.set(counters, {
                next_notification_id: nextNotification + 1
            }, { merge: true });
            return true;
        });
    }

    /** Descuenta una unidad y crea el super like solo si aún no existe. */
    async function give(uid, reviewId) {
        if (!Number.isSafeInteger(reviewId) || reviewId <= 0) {
            throw new HttpsError("invalid-argument", "Reseña inválida.");
        }
        const profile = await findProfile(uid);
        const reviewRef = firestore.collection("reviews").doc(String(reviewId));
        const likeRef = reviewRef.collection("superlikes").doc(String(profile.get("id")));
        const dislikeRef = reviewRef.collection("dislikes").doc(String(profile.get("id")));
        const oldNotices = await firestore.collection("notifications")
            .where("review_id", "==", reviewId).get();
        const dislikeNotices = oldNotices.docs.filter((document) =>
            document.get("actor_user_id") === profile.get("id") &&
            document.get("type") === "review_dislike"
        );
        return firestore.runTransaction(async (transaction) => {
            const [user, review, existing, dislike] = await Promise.all([
                transaction.get(profile.ref),
                transaction.get(reviewRef),
                transaction.get(likeRef),
                transaction.get(dislikeRef)
            ]);
            if (!user.exists || !review.exists || review.get("is_active") !== true) {
                throw new HttpsError("failed-precondition", "Perfil o reseña no disponible.");
            }
            if (existing.exists) {
                throw new HttpsError("already-exists", "Ya diste un DiviciS a esta reseña.");
            }
            const balance = user.get("superlikes_balance") || 0;
            if (!Number.isSafeInteger(balance) || balance < 1) {
                throw new HttpsError("failed-precondition", "No tienes DiviciS disponibles.");
            }
            if (dislike.exists) {
                transaction.delete(dislikeRef);
                for (const notice of dislikeNotices) transaction.delete(notice.ref);
            }
            transaction.update(profile.ref, { superlikes_balance: balance - 1 });
            transaction.create(likeRef, {
                user_id: profile.get("id"),
                created_at: FieldValue.serverTimestamp()
            });
            transaction.update(reviewRef, {
                superlikes_count: FieldValue.increment(1),
                ...(dislike.exists ? { dislikes_count: FieldValue.increment(-1) } : {})
            });
            return { balance: balance - 1 };
        });
    }

    return { prepare, processEvent, give };
}

module.exports = { createSuperlikePayments };
