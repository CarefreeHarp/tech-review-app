package com.example.devicersapp.ui.screens.activity

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.ActivityGroupContent

/** Representa el estado visible de la pantalla de actividad. */
data class ActivityState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val cardScale: Float = 1f,
    val currentProfile: com.example.devicersapp.ui.models.UserInfo? = null,
    val activityGroups: List<ActivityGroupContent> = emptyList(),
    val profileImages: Map<Int, String?> = emptyMap(),
    val actorNames: Map<Int, String> = emptyMap(),
    val verifiedActorIds: Set<Int> = emptySet(),
    // Autores que cumplen años hoy; se calculan al cargar para no decidir fechas al dibujar.
    val birthdayActorIds: Set<Int> = emptySet(),
    // Indica si hoy cumple años el usuario autenticado, para la torta de su foto en el encabezado.
    val isCurrentProfileBirthday: Boolean = false,
    val productNames: Map<Int, String> = emptyMap(),
    val loading: Boolean = false,
    // Recarga pedida al deslizar: la lista actual sigue visible hasta que llega la nueva.
    val refreshing: Boolean = false,
    val error: Int? = null,
    val followedUserIds: Set<Int> = emptySet(),
    val followsInProgress: Set<Int> = emptySet(),
    val followError: Int? = null,
    val pendingRequestUserIds: Set<Int> = emptySet(), /** Solicitudes aún pendientes en Firestore. */
    val requestsInProgress: Set<Int> = emptySet(), /** Solicitudes cuya aceptación o rechazo está en curso. */
    val requestError: Int? = null  /** Error al responder una solicitud. */
)
