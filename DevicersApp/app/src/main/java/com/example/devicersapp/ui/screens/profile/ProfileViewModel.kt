package com.example.devicersapp.ui.screens.profile


import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.ReviewCursor
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.models.UserInfo
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.ReliabilityRepository
import com.example.devicersapp.ui.models.toProfileContent
import com.example.devicersapp.ui.models.toReviewContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Consulta la fuente seleccionada y conserva el estado del perfil público seleccionado. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profiles: UserRepository,
    private val follows: FollowRepository,
    private val reliability: ReliabilityRepository
) : ViewModel() {
    private val state = MutableStateFlow(ProfileState())
    val uiState = state.asStateFlow()
    private var loadJob: Job? = null
    private var pageJob: Job? = null
    private var reviewCursor: ReviewCursor? = null
    private var profileUser: UserInfo? = null
    private var hasMoreSourceReviews = true

    /** Actualiza la distribución sin recargar datos ni descartar interacciones en curso. */
    /** Alterna el detalle de los parámetros de confiabilidad. */
    fun onReliabilityToggle() {
        state.update { it.copy(reliabilityExpanded = !it.reliabilityExpanded) }
    }

    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        state.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 1f
                    AppWindowSize.Large -> 0.7f
                },
                reviewColumnCount = when (windowSize) {
                    AppWindowSize.Compact -> 2
                    AppWindowSize.Intermediate -> 3
                    AppWindowSize.Large -> 4
                },
                actionHorizontalPadding = if (windowSize == AppWindowSize.Intermediate) {
                    windowWidth * 0.1f - 20.dp
                } else 0.dp
            )
        }
    }

    /** Carga el ID solicitado sin sustituir perfiles inválidos por datos de muestra. */
    fun loadProfile(profileId: String?) {
        if (state.value.followInProgress) return
        loadJob?.cancel()
        pageJob?.cancel()
        reviewCursor = null
        profileUser = null
        hasMoreSourceReviews = true
        val id = profileId?.toIntOrNull()
        if (id == null || id <= 0) {
            state.update {
                ProfileState(
                    windowSize = it.windowSize,
                    contentWidthFraction = it.contentWidthFraction,
                    reviewColumnCount = it.reviewColumnCount,
                    actionHorizontalPadding = it.actionHorizontalPadding,
                    error = R.string.profile_invalid_id
                )
            }
            return
        }
        state.update {
            ProfileState(
                windowSize = it.windowSize,
                contentWidthFraction = it.contentWidthFraction,
                reviewColumnCount = it.reviewColumnCount,
                actionHorizontalPadding = it.actionHorizontalPadding,
                loading = true
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val currentId = profiles.getAuthenticatedUser().id
                if (id == currentId) {
                    state.update {
                        ProfileState(
                            windowSize = it.windowSize,
                            contentWidthFraction = it.contentWidthFraction,
                            reviewColumnCount = it.reviewColumnCount,
                            actionHorizontalPadding = it.actionHorizontalPadding,
                            isOwnProfile = true
                        )
                    }
                    return@launch
                }
                val user = profiles.getById(id)
                profileUser = user
                val reviewCount = profiles.countProfileReviews(id)
                val followedIds = follows.getFollowedUserIds(currentId)
                val followsYou = currentId in follows.getFollowedUserIds(id)
                // Si la confiabilidad falla o aún no se calcula, el perfil se muestra igual.
                val userReliability = reliability.getUserReliability(id).getOrNull()
                state.update {
                    it.copy(
                        profile = user.toProfileContent(
                            reviewCount,
                            user.followersCount,
                            user.followsCount
                        ),
                        isFollowed = id in followedIds,
                        followsYou = followsYou,
                        isOwnProfile = false,
                        reliability = userReliability
                    )
                }
                fetchMoreReviews()
                state.update { it.copy(loading = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                state.update {
                    ProfileState(
                        windowSize = it.windowSize,
                        contentWidthFraction = it.contentWidthFraction,
                        reviewColumnCount = it.reviewColumnCount,
                        actionHorizontalPadding = it.actionHorizontalPadding,
                        error = R.string.public_profile_load_error
                    )
                }
            }
        }
    }

    /** Consulta otra página al llegar al final de la cuadrícula. */
    fun loadMoreReviews() {
        if (state.value.loading || state.value.loadingMore || !hasMoreSourceReviews) return
        state.update { it.copy(loadingMore = true, loadMoreError = null) }
        pageJob = viewModelScope.launch {
            try {
                fetchMoreReviews()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        loadingMore = false,
                        loadMoreError = R.string.public_profile_load_error
                    )
                }
            }
        }
    }

    private suspend fun fetchMoreReviews() {
        val user = profileUser ?: return
        val collected = mutableListOf<ReviewInfo>()
        var cursor = reviewCursor
        var hasMore = hasMoreSourceReviews
        while (hasMore && collected.size < 10) {
            val page = profiles.getProfileReviewPage(user.id, cursor)
            hasMore = page.size == 10
            for ((index, review) in page.withIndex()) {
                cursor = ReviewCursor(review.createdAt, review.id)
                if (review.isActive) collected += review
                if (collected.size == 10) {
                    hasMore = hasMore || index < page.lastIndex
                    break
                }
            }
        }
        val contents = profiles.attachProfileReviewProducts(collected, user).map { it.toReviewContent() }
        reviewCursor = cursor
        hasMoreSourceReviews = hasMore
        state.update {
            it.copy(
                reviews = it.reviews + contents,
                loadingMore = false,
                loadMoreError = null,
                hasMoreReviews = hasMoreSourceReviews
            )
        }
    }

    /** Cambia el botón de inmediato y confirma la relación; restaura el perfil si falla la escritura. */
    fun onFollowClick() {
        val original = state.value
        val profile = original.profile ?: return
        if (original.followInProgress || original.isOwnProfile) return
        val following = !original.isFollowed
        state.update {
            it.copy(
                isFollowed = following,
                followInProgress = true,
                followError = null
            )
        }
        viewModelScope.launch {
            try {
                val actor = profiles.getAuthenticatedUser()
                val status = follows.setFollowing(
                    actor.id,
                    profile.id.toInt(),
                    following
                ).getOrThrow()
                state.update { current ->
                    if (current.profile?.id != profile.id) current else current.copy(
                        isFollowed = status.isFollowing,
                        followInProgress = false,
                        profile = current.profile.copy(stats = current.profile.stats.map { stat ->
                            if (stat.labelResId == R.string.profile_followers) stat.copy(number = status.followersCount.toString()) else stat
                        })
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update { current ->
                    if (current.profile?.id != profile.id) current else current.copy(
                        isFollowed = original.isFollowed,
                        followInProgress = false,
                        followError = R.string.profile_follow_error
                    )
                }
            }
        }
    }


    /** Consume la navegación para que volver al perfil no abra otra vez el editor. */
    fun consumeConversationRequest() {
        state.update { it.copy(conversationParticipantId = null) }
    }

    /** Solicita abrir al destinatario sin escribir el chat; el primer envío lo establecerá. */
    fun onMessageClick() {
        val current = state.value
        val participantId = current.profile?.id?.toIntOrNull() ?: return
        if (current.isOwnProfile) return
        state.update { it.copy(conversationParticipantId = participantId) }
    }
}
