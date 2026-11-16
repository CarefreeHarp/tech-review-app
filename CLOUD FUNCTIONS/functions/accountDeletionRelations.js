/** Elimina relaciones y datos privados sin depender de una transacción global. */
function createAccountDeletionRelations({ firestore }) {
    async function deleteQuery(query) {
        while (true) {
            const page = await query.limit(200).get();
            if (page.empty) return;
            const batch = firestore.batch();
            for (const document of page.docs) batch.delete(document.ref);
            await batch.commit();
        }
    }

    /** Borra simultáneamente ambos lados; las funciones existentes recalculan contadores. */
    async function removeFollows(userId) {
        const user = firestore.collection("users").doc(String(userId));
        for (const [collection, mirror] of [["follows", "followers"], ["followers", "follows"]]) {
            while (true) {
                const page = await user.collection(collection).limit(100).get();
                if (page.empty) break;
                const batch = firestore.batch();
                for (const document of page.docs) {
                    batch.delete(document.ref);
                    batch.delete(firestore.collection("users").doc(document.id).collection(mirror).doc(String(userId)));
                }
                await batch.commit();
            }
        }
        // Las solicitudes privadas pueden estar en perfiles de otras personas.
        await deleteQuery(firestore.collectionGroup("follow_requests").where("requester_id", "==", userId));
        await deleteQuery(user.collection("follow_requests"));
    }

    /** Elimina guardados personales y notificaciones recibidas y emitidas. */
    async function removePrivateRelations(userId) {
        await deleteQuery(firestore.collection("users").doc(String(userId)).collection("review_bookmarks"));
        const notifications = firestore.collection("notifications");
        await deleteQuery(notifications.where("user_id", "==", userId));
        await deleteQuery(notifications.where("actor_user_id", "==", userId));
    }

    return { removeFollows, removePrivateRelations };
}

module.exports = { createAccountDeletionRelations };
