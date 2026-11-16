package com.example.devicersapp.ui.screens.activity

import com.example.devicersapp.data.config.BackendConfig

import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.CelebrationRepository
import com.example.devicersapp.data.repository.NotificationRepository
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.ActivityContent
import com.example.devicersapp.ui.models.ActivityGroupContent
import com.example.devicersapp.ui.models.ActivityType
import com.example.devicersapp.ui.models.NotificationActivityInfo
import com.example.devicersapp.ui.models.NotificationTypes
import com.example.devicersapp.ui.models.isBirthdayToday
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Carga las notificaciones del usuario autenticado y las agrupa por día para la pantalla de actividad. */
@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val users: UserRepository,
    private val notifications: NotificationRepository,
    private val follows: FollowRepository,
    private val celebrations: CelebrationRepository
) : ViewModel() {
    private val state = MutableStateFlow(ActivityState())
    val uiState = state.asStateFlow()

    /** Actualiza la distribución sin recargar datos ni descartar interacciones en curso. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        state.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                },
                cardScale = if (windowSize == AppWindowSize.Large) 1.5f else 1f
            )
        }
    }

    /** Consulta el perfil propio y sus notificaciones con los actores y artículos que muestran las tarjetas. */
    fun loadActivity() = load(refreshing = false)

    /** Recarga la actividad al deslizar hacia abajo, sin reemplazar la lista por el esqueleto. */
    fun onRefresh() = load(refreshing = true)

    private fun load(refreshing: Boolean) {
        val current = state.value
        if (current.loading || current.refreshing || current.followsInProgress.isNotEmpty() || current.requestsInProgress.isNotEmpty()) return
        state.update {
            it.copy(
                loading = !refreshing,
                refreshing = refreshing,
                error = null,
                followError = null
            )
        }
        viewModelScope.launch {
            try {
                val profile = users.getAuthenticatedUser()
                // Se marca la entrada, no el final de la carga: los avisos posteriores deben seguir pendientes.
                if (BackendConfig.USE_FIRESTORE) {
                    notifications.markNotificationsViewed(profile.id)
                }
                val followedIds = follows.getFollowedUserIds(profile.id)

                val pendingRequests =
                    follows.getPendingFollowRequests(profile.id)

                val pendingRequestIds: Set<Int> =
                    pendingRequests
                        .map { request -> request.requesterId }
                        .toSet()

                val activity = notifications.getActivity(profile.id).getOrThrow()

                val contents = activity
                    .mapNotNull { it.toActivityContent() }
                    .filter { content ->
                        content.type != ActivityType.FOLLOW_REQUEST ||
                                content.actorProfileId.toIntOrNull() in
                                pendingRequestIds
                    }
                    .sortedByDescending { it.time }

                state.update {
                    it.copy(
                        currentProfile = profile,
                        followedUserIds = followedIds,
                        activityGroups = contents.groupByDay(),
                        profileImages = activity.associate { item -> item.actor.id to item.actor.profileImageUrl },
                        actorNames = activity.associate { item -> item.actor.id to item.actor.username },
                        verifiedActorIds = activity.filter { item -> item.actor.isEmailVerified || item.actor.isAdmin }
                            .map { item -> item.actor.id }.toSet(),
                        birthdayActorIds = activity.filter { item -> isBirthdayToday(item.actor.birthDate) }
                            .map { item -> item.actor.id }.toSet(),
                        // La simulación del administrador también decora su foto del encabezado, solo en este teléfono.
                        isCurrentProfileBirthday = isBirthdayToday(profile.birthDate) ||
                            celebrations.isBirthdayPreviewEnabled(),
                        productNames = activity.mapNotNull { item ->
                            val reviewId = item.notification.reviewId ?: return@mapNotNull null
                            item.productName?.let { name -> reviewId to name }
                        }.toMap(),
                        loading = false,
                        pendingRequestUserIds = pendingRequestIds,
                        requestError = null,
                        refreshing = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = R.string.activity_load_error
                    )
                }
            }
        }
    }

    /** Sigue o deja de seguir al actor y comparte el resultado entre todas sus tarjetas. */
    fun onFollowClick(profileId: String) {
        val id = profileId.toIntOrNull()?.takeIf { it > 0 } ?: return
        val original = state.value
        if (original.loading || id == original.currentProfile?.id || id in original.followsInProgress) return
        if (original.activityGroups.none { group -> group.notifications.any { it.actorProfileId == profileId && it.showFollowAction } }) return
        val wasFollowed = id in original.followedUserIds
        val following = !wasFollowed
        state.update {
            it.copy(
                followedUserIds = if (following) it.followedUserIds + id else it.followedUserIds - id,
                followsInProgress = it.followsInProgress + id,
                followError = null
            )
        }
        viewModelScope.launch {
            try {
                val actor = users.getAuthenticatedUser()
                val status = follows.setFollowing(
                    actor.id,
                    id,
                    following
                ).getOrThrow()
                state.update {
                    it.copy(
                        followedUserIds = if (status.isFollowing) it.followedUserIds + id else it.followedUserIds - id,
                        followsInProgress = it.followsInProgress - id
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        followedUserIds = if (wasFollowed) it.followedUserIds + id else it.followedUserIds - id,
                        followsInProgress = it.followsInProgress - id,
                        followError = R.string.profile_follow_error
                    )
                }
            }
        }
    }

    /** Traduce el tipo persistido a la tarjeta visible; descarta tipos desconocidos o sin reseña de destino. */
    private fun NotificationActivityInfo.toActivityContent(): ActivityContent? {
        val type = when (notification.type) {
            NotificationTypes.FOLLOW -> ActivityType.FOLLOW
            NotificationTypes.FOLLOW_REQUEST -> ActivityType.FOLLOW_REQUEST
            NotificationTypes.REVIEW_LIKE, NotificationTypes.COMMENT_LIKE -> ActivityType.LIKE
            NotificationTypes.REVIEW_DISLIKE -> ActivityType.DISLIKE
            NotificationTypes.COMMENT, NotificationTypes.COMMENT_REPLY -> ActivityType.COMMENT
            NotificationTypes.FOLLOW_REQUEST_ACCEPTED -> ActivityType.FOLLOW_REQUEST_ACCEPTED
            NotificationTypes.SUPERLIKE_PURCHASE -> ActivityType.SUPERLIKE_PURCHASE
            else -> return null
        }
        if (
            type != ActivityType.SUPERLIKE_PURCHASE &&
            type != ActivityType.FOLLOW &&
            type != ActivityType.FOLLOW_REQUEST &&
            type != ActivityType.FOLLOW_REQUEST_ACCEPTED &&
            notification.reviewId == null
        ) return null
        val action = when (notification.type) {
            NotificationTypes.SUPERLIKE_PURCHASE -> R.string.activity_superlike_purchase
            NotificationTypes.FOLLOW -> R.string.activity_action_followed
            NotificationTypes.REVIEW_LIKE -> R.string.activity_action_liked_review
            NotificationTypes.REVIEW_DISLIKE -> R.string.activity_action_disliked_review
            NotificationTypes.COMMENT_LIKE -> R.string.discovery_activity_liked_comment
            NotificationTypes.FOLLOW_REQUEST -> R.string.activity_action_follow_request
            NotificationTypes.FOLLOW_REQUEST_ACCEPTED -> R.string.activity_action_request_accepted
            NotificationTypes.COMMENT_REPLY -> R.string.activity_action_replied_comment
            else -> R.string.discovery_activity_commented
        }
        return ActivityContent(
            id = notification.id,
            type = type,
            actorProfileId = actor.id.toString(),
            actionResId = action,
            targetReviewId = notification.reviewId,
            targetProfileId = actor.id.toString(),
            time = Instant.parse(notification.createdAt).toEpochMilli(),
            showFollowAction = type == ActivityType.FOLLOW
        )
    }

    /** Agrupa las tarjetas en hoy, ayer y anteriores según los días de calendario del dispositivo. */
    private fun List<ActivityContent>.groupByDay(now: Long = System.currentTimeMillis()): List<ActivityGroupContent> {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val groups = groupBy {
            val date = Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate()
            when {
                date >= today -> "today"
                date == today.minusDays(1) -> "yesterday"
                else -> "earlier"
            }
        }
        val titles = linkedMapOf(
            "today" to R.string.activity_group_today,
            "yesterday" to R.string.activity_group_yesterday,
            "earlier" to R.string.activity_group_earlier
        )
        return titles.mapNotNull { (id, title) ->
            groups[id]?.let {
                ActivityGroupContent(
                    id,
                    title,
                    it
                )
            }
        }
    }

    /**
     * Acepta o rechaza una solicitud dirigida al usuario actual.
     */
    fun onFollowRequestResponse(
        requesterProfileId: String,
        accept: Boolean
    ) {
        val requesterId =
            requesterProfileId.toIntOrNull()
                ?.takeIf { it > 0 } ?: return

        val current = state.value
        val targetId = current.currentProfile?.id ?: return

        if (
            current.loading ||
            requesterId == targetId ||
            requesterId !in current.pendingRequestUserIds ||
            requesterId in current.requestsInProgress
        ) return

        state.update {
            it.copy(
                requestsInProgress =
                    it.requestsInProgress + requesterId,
                requestError = null
            )
        }

        viewModelScope.launch {
            try {
                // Se comprueba de nuevo la identidad al escribir.
                val authenticatedId =
                    users.getAuthenticatedUser().id

                check(authenticatedId == targetId) {
                    "La cuenta autenticada cambió."
                }

                follows.respondToFollowRequest(
                    targetId = targetId,
                    requesterId = requesterId,
                    accept = accept
                ).getOrThrow()

                // Actualización inmediata: retirar la solicitud.
                state.update { currentState ->

                    val updatedGroups = currentState
                        .activityGroups
                        .mapNotNull { group ->

                            val remaining = group.notifications.filterNot {
                                it.type == ActivityType.FOLLOW_REQUEST &&
                                        it.actorProfileId == requesterProfileId
                            }

                            if (remaining.isEmpty()) {
                                null
                            } else {
                                group.copy(notifications = remaining)
                            }
                        }

                    currentState.copy(
                        activityGroups = updatedGroups,
                        pendingRequestUserIds =
                            currentState.pendingRequestUserIds -
                                    requesterId,
                        requestsInProgress =
                            currentState.requestsInProgress -
                                    requesterId,
                        requestError = null
                    )
                }

                // Volver a consultar las notificaciones
                // sin abandonar la pantalla.
                loadActivity()

            } catch (cancelled: CancellationException) {
                state.update {
                    it.copy(
                        requestsInProgress =
                            it.requestsInProgress - requesterId
                    )
                }
                throw cancelled

            } catch (error: Exception) {
                state.update {
                    it.copy(
                        requestsInProgress =
                            it.requestsInProgress - requesterId,
                        requestError =
                            R.string.activity_request_error
                    )
                }
            }
        }
    }
}