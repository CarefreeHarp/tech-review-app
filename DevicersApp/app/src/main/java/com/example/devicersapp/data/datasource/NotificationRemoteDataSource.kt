package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*

/** Operaciones de notificaciones; devuelve modelos comunes y propaga los errores de la fuente seleccionada. */
interface NotificationRemoteDataSource {
    /** Consulta limitada para la campana; no descarga la actividad completa. */
    suspend fun getLatestNotification(userId: Int): NotificationInfo? =
        throw UnsupportedOperationException("La consulta limitada requiere Firestore.")

    /** Marca la entrada a actividad con hora del servidor, sin marcar documentos uno por uno. */
    suspend fun markNotificationsViewed(userId: Int): Unit =
        throw UnsupportedOperationException("La marca de visita requiere Firestore.")

    suspend fun getNotifications(userId: Int): List<NotificationInfo>
}
