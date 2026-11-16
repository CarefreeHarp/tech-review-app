package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.data.dto.ResponseDTO.firestore.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.firestore.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Implementa las operaciones de notificaciones con las rutas y campos de Firestore v9. */
class NotificationRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : NotificationRemoteDataSource {
    /**
     * Cuenta en el servidor las notificaciones posteriores a la última visita, sin descargar documentos:
     * la agregación count() cobra una lectura por cada mil coincidencias.
     * AggregateSource.SERVER es la única fuente posible: el conteo nunca sale de una caché desactualizada.
     */
    override suspend fun countNotificationsSince(userId: Int, since: String?): Int {
        require(userId > 0)
        var query: Query = firestore.collection("notifications").whereEqualTo("user_id", userId)
        if (since != null) {
            val viewedAt = java.time.Instant.parse(since)
            // El orden descendente coincide con el índice compuesto (user_id, created_at) ya desplegado.
            query = query.whereGreaterThan("created_at", Timestamp(viewedAt.epochSecond, viewedAt.nano))
                .orderBy("created_at", Query.Direction.DESCENDING)
        }
        return query.count().get(AggregateSource.SERVER).await().count.toInt()
    }

    override suspend fun markNotificationsViewed(userId: Int) {
        require(userId > 0)
        firestore.collection("users").document(userId.toString())
            .update(NotificationsViewedFirestoreFields.fields()).await()
    }

    override suspend fun getNotifications(userId: Int): List<NotificationInfo> {
        require(userId > 0)
        return firestore.collection("notifications").whereEqualTo(
            "user_id",
            userId
        ).get(Source.SERVER).await().documents
            .map { it.toNotificationFirestoreDto().toNotificationInfo() }
    }
}
