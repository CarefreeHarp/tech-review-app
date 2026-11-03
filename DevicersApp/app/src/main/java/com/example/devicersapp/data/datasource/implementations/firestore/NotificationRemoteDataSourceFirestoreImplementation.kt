package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.data.dto.ResponseDTO.firestore.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.firestore.*
import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Implementa las operaciones de notificaciones con las rutas y campos de Firestore v9. */
class NotificationRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : NotificationRemoteDataSource {
    /**
     * Consulta una sola notificación para decidir el indicador de la campana.
     * Source.SERVER evita dar por revisadas las novedades a partir de una caché desactualizada.
     * Sin acceso al servidor, propaga el error en vez de recurrir a la caché como get() por defecto.
     */
    override suspend fun getLatestNotification(userId: Int): NotificationInfo? {
        require(userId > 0)
        return firestore.collection("notifications").whereEqualTo(
            "user_id",
            userId
        )
            .orderBy(
                "created_at",
                Query.Direction.DESCENDING
            ).limit(1).get(Source.SERVER).await()
            .documents.firstOrNull()?.toNotificationFirestoreDto()?.toNotificationInfo()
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
