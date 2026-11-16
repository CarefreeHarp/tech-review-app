const { createDeletionProgress } = require("./accountDeletionProgress");
const { createAccountDeletionContent } = require("./accountDeletionContent");
const { createAccountDeletionRelations } = require("./accountDeletionRelations");
const { createAccountDeletionChats } = require("./accountDeletionChats");
const { FieldValue, Timestamp } = require("firebase-admin/firestore");

/** Orquesta etapas reanudables de la eliminación de una cuenta de Firebase. */
function createAccountDeletionController({ admin, firestore, bucket }) {
    const progress = createDeletionProgress({
        firestore,
        fieldValue: FieldValue,
        timestamp: Timestamp
    });
    const content = createAccountDeletionContent({ firestore });
    const relations = createAccountDeletionRelations({ firestore });
    const chats = createAccountDeletionChats({ firestore, bucket });
    const stages = [
        "block",
        "content",
        "reactions",
        "follows",
        "private_relations",
        "chats",
        "profile_files",
        "profile",
        "authentication"
    ];

    /** Prepara el registro antes de efectuar cualquier operación irreversible. */
    async function prepare(uid) {
        const processRef = progress.processes.doc(uid);
        const profiles = await firestore.collection("users").where("firebase_uid", "==", uid).limit(2).get();
        if (profiles.size !== 1) throw new Error("No se encontró un único perfil para la sesión.");
        const userId = profiles.docs[0].get("id");
        if (!Number.isInteger(userId) || userId <= 0) throw new Error("El perfil no tiene un ID válido.");
        await firestore.runTransaction(async (transaction) => {
            const current = await transaction.get(processRef);
            if (!current.exists) {
                transaction.create(processRef, {
                    userId,
                    firebaseUid: uid,
                    stage: stages[0],
                    status: "pending",
                    attempts: 0,
                    updatedAt: FieldValue.serverTimestamp()
                });
            }
        });
        return processRef;
    }

    /** Ejecuta cada etapa de manera que repetirla después de una interrupción sea seguro. */
    async function run(processRef) {
        const lease = await progress.acquire(processRef);
        if (!lease) return false;
        try {
            const process = (await processRef.get()).data();
            const { userId, firebaseUid } = process;
            const userRef = firestore.collection("users").doc(String(userId));
            const handlers = {
                block: async () => {
                    await admin.auth().updateUser(firebaseUid, { disabled: true });
                    await admin.auth().revokeRefreshTokens(firebaseUid);
                    await userRef.update({ deletion_in_progress: true });
                },
                content: () => content.anonymizeContent(userId),
                reactions: () => content.anonymizeReactions(userId),
                follows: () => relations.removeFollows(userId),
                private_relations: () => relations.removePrivateRelations(userId),
                chats: () => chats.processChats(userId),
                profile_files: async () => {
                    await bucket.deleteFiles({ prefix: `profileImages/${firebaseUid}/` });
                    try {
                        await bucket.file(`profileImages/${firebaseUid}.jpg`).delete();
                    } catch (error) {
                        if (error.code !== 404) throw error;
                    }
                    try {
                        await bucket.file(`profileImages/${userId}.jpg`).delete();
                    } catch (error) {
                        if (error.code !== 404) throw error;
                    }
                },
                profile: async () => {
                    await firestore.recursiveDelete(userRef);
                },
                authentication: async () => {
                    try {
                        await admin.auth().deleteUser(firebaseUid);
                    } catch (error) {
                        if (error.code !== "auth/user-not-found") throw error;
                    }
                }
            };
            const start = stages.indexOf(lease.stage);
            if (start < 0) throw new Error("Etapa de eliminación desconocida.");
            for (let index = start; index < stages.length; index++) {
                await handlers[stages[index]]();
                if (index + 1 < stages.length) {
                    await progress.advance(processRef, lease.leaseId, stages[index + 1]);
                }
            }
            await progress.complete(processRef, lease.leaseId);
            return true;
        } catch (error) {
            await progress.fail(processRef, lease.leaseId, error);
            throw error;
        }
    }

    return { prepare, run, processes: progress.processes };
}

module.exports = { createAccountDeletionController };
