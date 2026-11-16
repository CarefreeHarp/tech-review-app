package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*

/** Operaciones de notificaciones; devuelve modelos comunes y propaga los errores de la fuente seleccionada. */
interface NotificationRemoteDataSource {
    /**
     * Cuenta, sin descargarlas, las notificaciones recibidas después de [since] para el número de la campana.
     *
     * @param since Fecha ISO-8601 de la última visita a actividad; null cuenta todas las notificaciones.
     */
    suspend fun countNotificationsSince(userId: Int, since: String?): Int =
        throw UnsupportedOperationException("El conteo de notificaciones requiere Firestore.")

    /** Marca la entrada a actividad con hora del servidor, sin marcar documentos uno por uno. */
    suspend fun markNotificationsViewed(userId: Int): Unit =
        throw UnsupportedOperationException("La marca de visita requiere Firestore.")

    suspend fun getNotifications(userId: Int): List<NotificationInfo>
}
