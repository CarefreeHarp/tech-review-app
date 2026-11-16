/** Gestiona el cierre y la eliminación reanudable de conversaciones. */
function createAccountDeletionChats({ firestore, bucket }) {
    /**
     * Marca el primer participante eliminado o reserva la limpieza si ambos se eliminaron.
     * La marca separada distingue un reintento del primer borrado del segundo participante.
     */
    async function markChat(chatRef, userId) {
        return firestore.runTransaction(async (transaction) => {
            const snapshot = await transaction.get(chatRef);
            if (!snapshot.exists) return false;
            const chat = snapshot.data();
            if (chat.first_user_id !== userId && chat.second_user_id !== userId) return false;
            if (chat.deletionCleanup === true) return true;
            if (chat.deletedAccount == null) {
                transaction.update(chatRef, { deletedAccount: userId });
                return false;
            }
            if (chat.deletedAccount === userId) return false;
            transaction.update(chatRef, { deletionCleanup: true });
            return true;
        });
    }

    /** Borra el archivo antes del mensaje para conservar la ruta si Storage falla. */
    async function removeChat(chatRef) {
        const collections = await chatRef.listCollections();
        for (const collection of collections) {
            while (true) {
                const page = await collection.limit(100).get();
                if (page.empty) break;
                for (const document of page.docs) {
                    const imagePath = document.get("image_storage_path");
                    if (typeof imagePath === "string" && imagePath.length > 0) {
                        try {
                            await bucket.file(imagePath).delete();
                        } catch (error) {
                            if (error.code !== 404) throw error;
                        }
                    }
                    await firestore.recursiveDelete(document.ref);
                }
            }
        }
        await chatRef.delete();
    }

    /** Inspecciona ambas posiciones del usuario, sin recorrer los chats de otras cuentas. */
    async function processChats(userId) {
        const chats = firestore.collection("chats");
        for (const field of ["first_user_id", "second_user_id"]) {
            let last = null;
            while (true) {
                let query = chats.where(field, "==", userId).orderBy("__name__").limit(100);
                if (last) query = query.startAfter(last);
                const page = await query.get();
                if (page.empty) break;
                for (const document of page.docs) {
                    if (await markChat(document.ref, userId)) await removeChat(document.ref);
                }
                last = page.docs[page.docs.length - 1];
            }
        }
    }

    return { processChats };
}

module.exports = { createAccountDeletionChats };
