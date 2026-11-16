const { randomUUID } = require("node:crypto");

/**
 * Coordina un proceso reanudable sin permitir que dos ejecuciones avancen a la vez.
 * El controlador que utiliza este módulo debe hacer cada etapa idempotente: puede terminar
 * sus escrituras y fallar antes de guardar el avance.
 */
function createDeletionProgress({
    firestore,
    fieldValue,
    timestamp,
    leaseDurationMs = 10 * 60 * 1000
}) {
    const processes = firestore.collection("deletion_process");

    /** Reserva una ejecución; un bloqueo vencido puede recuperarse tras una interrupción. */
    async function acquire(processRef) {
        const leaseId = randomUUID();
        return firestore.runTransaction(async (transaction) => {
            const snapshot = await transaction.get(processRef);
            if (!snapshot.exists) return null;
            const current = snapshot.data();
            const now = Date.now();
            if (current.leaseExpiresAt && current.leaseExpiresAt.toMillis() > now) return null;
            transaction.update(processRef, {
                leaseId,
                leaseExpiresAt: timestamp.fromMillis(now + leaseDurationMs),
                status: "processing",
                updatedAt: fieldValue.serverTimestamp()
            });
            return { leaseId, stage: current.stage };
        });
    }

    /** Renueva el bloqueo al avanzar una etapa ya terminada. */
    async function advance(processRef, leaseId, nextStage) {
        await firestore.runTransaction(async (transaction) => {
            const snapshot = await transaction.get(processRef);
            if (!snapshot.exists || snapshot.get("leaseId") !== leaseId) {
                throw new Error("El proceso de eliminación perdió su bloqueo.");
            }
            transaction.update(processRef, {
                stage: nextStage,
                leaseExpiresAt: timestamp.fromMillis(Date.now() + leaseDurationMs),
                lastError: fieldValue.delete(),
                updatedAt: fieldValue.serverTimestamp()
            });
        });
    }

    /** Registra el fallo y permite que el siguiente reintento retome la etapa pendiente. */
    async function fail(processRef, leaseId, error) {
        await firestore.runTransaction(async (transaction) => {
            const snapshot = await transaction.get(processRef);
            if (!snapshot.exists || snapshot.get("leaseId") !== leaseId) return;
            transaction.update(processRef, {
                status: "pending",
                attempts: fieldValue.increment(1),
                lastError: String(error.message || error).slice(0, 500),
                leaseId: fieldValue.delete(),
                leaseExpiresAt: fieldValue.delete(),
                updatedAt: fieldValue.serverTimestamp()
            });
        });
    }

    /** Elimina el registro solo después de haber completado todas las etapas. */
    async function complete(processRef, leaseId) {
        await firestore.runTransaction(async (transaction) => {
            const snapshot = await transaction.get(processRef);
            if (!snapshot.exists || snapshot.get("leaseId") !== leaseId) {
                throw new Error("El proceso de eliminación perdió su bloqueo.");
            }
            transaction.delete(processRef);
        });
    }

    return {
        processes,
        acquire,
        advance,
        fail,
        complete
    };
}

module.exports = { createDeletionProgress };
