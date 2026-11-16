package com.example.devicersapp.data.datasource

import com.example.devicersapp.data.utils.Utils
import com.example.devicersapp.ui.models.SuperlikePackage
import com.example.devicersapp.ui.models.SuperlikeCheckout
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

/** Consulta Firestore y comunica las operaciones protegidas a Cloud Functions. */
class SuperlikeRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) {
    suspend fun packages(): List<SuperlikePackage> = firestore.collection("superlike_packages")
        .whereEqualTo("is_active", true)
        .get().await().documents.map { document ->
            SuperlikePackage(
                id = document.id,
                quantity = requireNotNull(document.getLong("quantity")).toInt(),
                amountInCents = requireNotNull(document.getLong("amount_in_cents"))
            )
        }.sortedBy { it.quantity }

    /** Escucha el saldo para mostrar una acreditación aunque llegue después del checkout. */
    fun observeBalance(): Flow<Int> = callbackFlow {
        val uid = Utils.getCurrentUserId()
        check(uid.isNotBlank())
        val registration = firestore.collection("users")
            .whereEqualTo("firebase_uid", uid)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else {
                    val balance = snapshot?.documents?.firstOrNull()
                        ?.getLong("superlikes_balance")?.toInt() ?: 0
                    trySend(balance)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun superlikeCount(reviewId: Int): Int = firestore.collection("reviews")
        .document(reviewId.toString()).get().await()
        .getLong("superlikes_count")?.toInt() ?: 0

    suspend fun hasSuperlike(reviewId: Int): Boolean {
        val uid = Utils.getCurrentUserId()
        check(uid.isNotBlank())
        val profile = firestore.collection("users")
            .whereEqualTo("firebase_uid", uid)
            .limit(1).get().await().documents.firstOrNull()
            ?: error("No existe el perfil autenticado.")
        return firestore.collection("reviews").document(reviewId.toString())
            .collection("superlikes").document(profile.id).get().await().exists()
    }

    /** Escucha el estado persistido del intento sin confiar en la redirección web. */
    fun observePayment(reference: String): Flow<String> = callbackFlow {
        val registration = firestore.collection("superlike_payments")
            .document(reference)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else {
                    snapshot?.getString("status")?.let { trySend(it) }
                }
            }
        awaitClose { registration.remove() }
    }

    /** Valida el contrato de la función antes de entregar la información al ViewModel. */
    suspend fun prepare(packageId: String): SuperlikeCheckout {
        val result = functions.getHttpsCallable("prepareSuperlikePurchase")
            .call(mapOf("packageId" to packageId)).await()
        val data = result.data as Map<*, *>
        return SuperlikeCheckout(
            reference = requireNotNull(data["reference"] as? String),
            amountInCents = (data["amountInCents"] as Number).toLong(),
            currency = requireNotNull(data["currency"] as? String),
            publicKey = requireNotNull(data["publicKey"] as? String),
            signature = requireNotNull(data["signature"] as? String)
        )
    }

    suspend fun give(reviewId: Int): Int {
        val result = functions.getHttpsCallable("giveSuperlike")
            .call(mapOf("reviewId" to reviewId)).await()
        val values = result.data as Map<*, *>
        return (values["balance"] as Number).toInt()
    }
}

