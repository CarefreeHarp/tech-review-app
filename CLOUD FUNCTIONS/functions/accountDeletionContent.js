const { createHash } = require("node:crypto");

/**
 * Anonimiza contenido público y reacciones preservando su número y relaciones.
 * Se consulta nuevamente hasta vaciar cada página para poder reanudar tras una interrupción.
 */
function createAccountDeletionContent({ firestore }) {
    /** Actualiza lotes pequeños para no depender del tamaño total del perfil. */
    async function anonymizeQuery(query, fields) {
        while (true) {
            const page = await query.limit(200).get();
            if (page.empty) return;
            const batch = firestore.batch();
            for (const document of page.docs) {
                batch.update(document.ref, fields);
            }
            await batch.commit();
        }
    }

    /** Conserva reseñas, ubicación, comentarios y solicitudes sin asociarlos al perfil eliminado. */
    async function anonymizeContent(userId) {
        await anonymizeQuery(
            firestore.collection("reviews").where("user_id", "==", userId),
            { user_id: null }
        );
        await anonymizeQuery(
            firestore.collectionGroup("comments").where("user_id", "==", userId),
            {
                user_id: null,
                user_username: null,
                user_profile_image_url: null
            }
        );
        await anonymizeQuery(
            firestore.collection("product_requests").where("user_id", "==", userId),
            { user_id: null }
        );
        // Conserva el registro de la compra sin dejar identificadores del perfil eliminado.
        await anonymizeQuery(
            firestore.collection("superlike_payments").where("user_id", "==", userId),
            {
                user_id: null,
                firebase_uid: null
            }
        );
    }

    /**
     * Cambia la ruta de cada reacción porque el ID anterior identifica al usuario.
     * La ruta derivada de la original garantiza que un reintento no duplique la reacción.
     */
    async function anonymizeReactions(userId) {
        for (const collection of ["likes", "dislikes", "superlikes"]) {
            const query = firestore.collectionGroup(collection).where("user_id", "==", userId);
            while (true) {
                const page = await query.limit(100).get();
                if (page.empty) break;
                for (const document of page.docs) {
                    const digest = createHash("sha256").update(document.ref.path).digest("hex");
                    const anonymousRef = document.ref.parent.doc(`anonymous_${digest}`);
                    await firestore.runTransaction(async (transaction) => {
                        const original = await transaction.get(document.ref);
                        if (!original.exists || original.get("user_id") !== userId) return;
                        const anonymous = await transaction.get(anonymousRef);
                        if (!anonymous.exists) {
                            const fields = original.data();
                            delete fields.notification_id;
                            transaction.set(anonymousRef, {
                                ...fields,
                                user_id: null
                            });
                        }
                        transaction.delete(document.ref);
                    });
                }
            }
        }
    }

    return { anonymizeContent, anonymizeReactions };
}

module.exports = { createAccountDeletionContent };
