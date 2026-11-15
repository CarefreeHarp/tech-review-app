package com.example.devicersapp.ui.screens.home

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.withDisplayDate

import com.example.devicersapp.data.config.BackendConfig
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.NotificationRepository
import com.example.devicersapp.ui.models.ChatMessageDraft
import com.example.devicersapp.ui.models.ChatMessageType
import com.example.devicersapp.ui.models.ReviewShareState

import com.example.devicersapp.data.repository.ReviewLikeRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.FollowRepository
import kotlinx.coroutines.Job
import com.example.devicersapp.data.repository.UserRepository

import androidx.lifecycle.ViewModel
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.FeedReviewContent
import com.example.devicersapp.ui.models.ReviewCursor
import com.example.devicersapp.ui.models.ReviewInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject
import com.example.devicersapp.data.repository.ReviewBookmarkRepository
import com.example.devicersapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Conserva y modifica el estado de la pantalla principal. */

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val articleReviews: ReviewRepository,
    private val users: UserRepository,
    private val reviewLikes: ReviewLikeRepository,
    private val reviewBookmarks: ReviewBookmarkRepository,
    private val notifications: NotificationRepository,
    private val chats: ChatRepository,
    private val follows: FollowRepository,
    private val userPreferences: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeState(isLoading = true))
    val uiState: StateFlow<HomeState> = _uiState

    /** ID numérico del usuario autenticado; identifica sus likes y no se muestra en pantalla. */
    private var currentUserId: Int? = null

    private var loadJob: Job? = null
    private var pageJob: Job? = null
    private var recentJob: Job? = null
    private var reviewCursor: ReviewCursor? = null
    private var hasMoreSourceReviews = true
    private var followedAuthorIds: Set<Int>? = null
    private var approvedFollowedIds: Set<Int> = emptySet() //IDs de las cuentas con seguimiento aprobado.Se utiliza para comprobar el acceso a cuentas privadas
    private var savedReviewIds: Set<Int> = emptySet()
    private val authorLikeVisibilityCache = mutableMapOf<Int, Boolean>()

    /**
     * Guarda temporalmente si una cuenta es privada durante la paginación del feed.
     */
    private val authorPrivacyCache = mutableMapOf<Int, Boolean>()

    /** Clasifica el ancho comunicado por la vista sin recargar datos ni alterar las interacciones. */
    fun onWindowWidthChanged(width: Dp) {
        val windowSize = AppWindowSize.fromWidth(width)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = if (windowSize == AppWindowSize.Large) 0.7f else 1f
            )
        }
    }

    /** Recarga Para ti o reinicia la escucha de Siguiendo al volver a Home. */
    fun onResume() {
        loadFeed()
        if (BackendConfig.USE_FIRESTORE) checkNotifications()
        authorLikeVisibilityCache.clear()
    }

    /** Comprueba una única notificación por entrada a Home, sin sustituir el estado si falla la red. */
    private fun checkNotifications() {
        viewModelScope.launch {
            try {
                val pending = notifications.hasUnseenNotifications(users.getAuthenticatedUser())
                _uiState.update {
                    it.copy(
                        hasUnseenNotifications = pending,
                        notificationCheckFailed = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(notificationCheckFailed = true) }
            }
        }
    }

    /** Retira la escucha cuando Home deja de ser visible. */
    fun onStop() {
        loadJob?.cancel()
        pageJob?.cancel()
        recentJob?.cancel()
    }

    /** Reinicia el cursor al entrar al feed o cambiar de pestaña. */
    private fun loadFeed() {
        authorPrivacyCache.clear()
        loadJob?.cancel()
        pageJob?.cancel()
        recentJob?.cancel()
        reviewCursor = null
        hasMoreSourceReviews = true
        _uiState.update {
            it.copy(
                isLoading = true,
                isLoadingMore = false,
                hasMoreReviews = false,
                loadMoreError = null,
                errorMessageResId = null,
                feedReviews = emptyList(),
                allFeedReviews = emptyList()
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val userId = users.getAuthenticatedUser().id
                currentUserId = userId
                savedReviewIds = try {
                    reviewBookmarks.getReviewBookmarks(userId).map { it.reviewId }.toSet()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptySet()
                }

                // Obtener los seguimientos aprobados del usuario actual.
                val followedIds = follows.getFollowedUserIds(userId)

                approvedFollowedIds = followedIds

                // Para ti consulta el feed general.
                // Siguiendo consulta solamente los autores seguidos.
                followedAuthorIds =
                    if (_uiState.value.isForYouSelected) {
                        null
                    } else {
                        followedIds
                    }

                if (followedAuthorIds?.isEmpty() == true) hasMoreSourceReviews = false
                fetchMoreReviews(userId)
                _uiState.update { it.copy(isLoading = false) }
                followedAuthorIds?.let(::observeRecentReviews)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessageResId = if (error is IOException) R.string.home_feed_error_connection else R.string.home_feed_error_server
                    )
                }
            }
        }
    }

    private fun observeRecentReviews(authorIds: Set<Int>) {
        recentJob = viewModelScope.launch {
            var previous: List<ReviewInfo>? = null
            try {
                articleReviews.listenRecentReviews(authorIds).collect { recent ->
                    if (previous != null && previous != recent) loadFeed()
                    previous = recent
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // La carga por páginas mantiene sus propios mensajes y reintentos.
            }
        }
    }

    /** Solicita las siguientes diez reseñas sin ocultar las que ya están visibles. */
    fun loadMoreReviews() {
        val userId = currentUserId ?: return
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMoreReviews) return
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        pageJob = viewModelScope.launch {
            try {
                fetchMoreReviews(userId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        loadMoreError = R.string.home_feed_error_server
                    )
                }
            }
        }
    }

    private suspend fun fetchMoreReviews(userId: Int) {
        val records = mutableListOf<ReviewInfo>()
        var cursor = reviewCursor
        var hasMore = hasMoreSourceReviews
        val currentFollowedIds = followedAuthorIds

        while (hasMore && records.size < 10) {
            val page = currentFollowedIds?.let { articleReviews.getReviewsPageByUsers(it, cursor) }
                ?: articleReviews.getReviewPage(null, cursor)
            hasMore = page.size == 10

            // En "Para ti" necesitamos comprobar la privacidad.
            // En "Siguiendo" ya consultamos autores seguidos.
            val authorPrivacy =
                if (currentFollowedIds == null) {
                    val authorsToCheck = page
                        .map { it.userId }
                        .toSet()
                        .filter { authorId ->
                            authorId != userId &&
                                    authorId !in approvedFollowedIds
                        }
                        .toSet()

                    getAuthorsPrivacy(authorsToCheck)
                } else {
                    emptyMap()
                }

            for ((index, review) in page.withIndex()) {
                cursor = ReviewCursor(review.createdAt, review.id)
                val canShowReview =
                    if (currentFollowedIds == null) {
                        // PARA TI:
                        // 1. Mis propias reseñas.
                        // 2. Reseñas de personas que sigo.
                        // 3. Reseñas de cuentas públicas.
                        review.userId == userId ||
                                review.userId in approvedFollowedIds ||
                                authorPrivacy[review.userId] == false
                    } else {
                        // SIGUIENDO:
                        // Solo reseñas de personas que sigo.
                        review.userId in currentFollowedIds
                    }

                if (review.isActive && canShowReview) {
                    records += review
                }
                if (records.size == 10) {
                    hasMore = hasMore || index < page.lastIndex
                    break
                }
            }
        }

        val feedPage = articleReviews.getFeedPage(records, userId)

        val likeVisibility = getAuthorsLikeVisibility(
            feedPage.map { it.authorId }.toSet()
        )

        val feed = feedPage.map { review ->
            review.copy(
                isBookmarked = review.reviewId in savedReviewIds,
                hideLikeCounts = likeVisibility[review.authorId] ?: true
            )
        }

        // PRUEBA LOGCAT
        feed.forEach { review ->
            android.util.Log.d(
                "DEVICERS_PREFS",
                "FEED reviewId=${review.reviewId}, " +
                        "authorId=${review.authorId}, " +
                        "hideLikeCounts=${review.hideLikeCounts}, " +
                        "likes=${review.likes}"
            )
        }

        reviewCursor = cursor
        hasMoreSourceReviews = hasMore
        _uiState.update {
            val combined = it.allFeedReviews + feed
            it.copy(
                allFeedReviews = combined,
                feedReviews = combined,
                hasMoreReviews = hasMore,
                isLoadingMore = false,
                loadMoreError = null
            )
        }
    }

    /** Vuelve a solicitar el feed después de un error de carga. */
    fun onRetryClick() {
        loadFeed()
    }

    /**
     * Da o quita el like de una reseña. La tarjeta cambia de inmediato y después adopta el estado
     * confirmado por la fuente de datos, o recupera el anterior si la escritura falla.
     */
    fun onLikeClick(reviewId: Int) {
        val userId = currentUserId ?: return
        val current = _uiState.value
        if (reviewId in current.pendingLikeReviewIds) return
        val original = current.allFeedReviews.firstOrNull { it.reviewId == reviewId } ?: return

        updateLike(
            reviewId = reviewId,
            isLiked = !original.isLiked,
            likes = if (original.isLiked) original.likes - 1 else original.likes + 1,
            isPending = true
        )
        viewModelScope.launch {
            reviewLikes.sendReviewLike(
                reviewId,
                userId
            )
                .onSuccess { status ->
                    updateLike(
                        reviewId,
                        status.isLiked,
                        status.likes,
                        isPending = false
                    )
                }
                .onFailure {
                    updateLike(
                        reviewId,
                        original.isLiked,
                        original.likes,
                        isPending = false
                    )
                }
        }
    }

    /** Alterna el guardado de la reseña de manera optimista en la UI y persiste en Firestore. */
    fun onBookmarkClick(reviewId: Int) {
        val userId = currentUserId ?: return
        val original = _uiState.value.allFeedReviews.firstOrNull { it.reviewId == reviewId } ?: return
        val targetState = !original.isBookmarked

        // Cambio visual optimista inmediato
        updateBookmark(reviewId, targetState)

        viewModelScope.launch {
            reviewBookmarks.toggleReviewBookmark(userId, reviewId)
                .onSuccess { finalState ->
                    updateBookmark(reviewId, finalState)
                }
                .onFailure {
                    // Revertir al estado original en caso de error
                    updateBookmark(reviewId, original.isBookmarked)
                }
        }
    }

    private fun updateBookmark(reviewId: Int, isBookmarked: Boolean) {
        fun List<FeedReviewContent>.withBookmark() = map {
            if (it.reviewId == reviewId) it.copy(isBookmarked = isBookmarked) else it
        }
        _uiState.update { current ->
            current.copy(
                allFeedReviews = current.allFeedReviews.withBookmark(),
                feedReviews = current.feedReviews.withBookmark()
            )
        }
    }

    /** Aplica el estado de like a la reseña tanto en el feed completo como en la pestaña visible. */
    private fun updateLike(
        reviewId: Int,
        isLiked: Boolean,
        likes: Int,
        isPending: Boolean
    ) {
        fun List<FeedReviewContent>.withLike() =
            map {
                if (it.reviewId == reviewId) it.copy(
                    isLiked = isLiked,
                    likes = likes
                ) else it
            }

        _uiState.update { current ->
            current.copy(
                allFeedReviews = current.allFeedReviews.withLike(),
                feedReviews = current.feedReviews.withLike(),
                pendingLikeReviewIds = if (isPending) current.pendingLikeReviewIds + reviewId
                else current.pendingLikeReviewIds - reviewId
            )
        }
    }

    /** Selecciona Para ti y realiza una consulta puntual del feed general. */
    fun onForYouClick() {
        _uiState.update {
            it.copy(
                isForYouSelected = true,
                feedReviews = emptyList()
            )
        }
        loadFeed()
    }

    /** Selecciona Siguiendo y escucha únicamente las reseñas de las cuentas seguidas. */
    fun onFollowingClick() {
        _uiState.update {
            it.copy(
                isForYouSelected = false,
                feedReviews = emptyList()
            )
        }
        loadFeed()
    }

    private var shareJob: Job? = null

    /** Abre el panel y escucha solo conversaciones del usuario actual. */
    fun openReviewShare(reviewId: Int) {
        shareJob?.cancel()
        _uiState.update {
            it.copy(
                share = ReviewShareState(
                    reviewId = reviewId,
                    isLoading = true
                )
            )
        }
        shareJob = viewModelScope.launch {
            try {
                val userId = users.getAuthenticatedUser().id
                chats.listenChats(userId).collect { records ->
                    _uiState.update {
                        it.copy(
                            share = it.share.copy(
                                chats = records.map { chat -> chat.withDisplayDate() },
                                isLoading = false
                            )
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        share = it.share.copy(
                            isLoading = false,
                            error = R.string.chat_load_error
                        )
                    )
                }
            }
        }
    }

    fun closeReviewShare() {
        if (_uiState.value.share.isSending) return
        shareJob?.cancel()
        _uiState.update { it.copy(share = ReviewShareState()) }
    }

    /** Conserva la reseña seleccionada si falla el envío, para que pueda reintentarse. */
    fun shareReviewTo(chatId: String) {
        val share = _uiState.value.share
        val reviewId = share.reviewId ?: return
        if (share.isSending || share.chats.none { it.chat.id == chatId }) return
        _uiState.update {
            it.copy(
                share = it.share.copy(
                    isSending = true,
                    error = null
                )
            )
        }
        viewModelScope.launch {
            try {
                chats.sendMessage(
                    chatId,
                    users.getAuthenticatedUser().id,
                    ChatMessageDraft(
                        ChatMessageType.REVIEW,
                        reviewId = reviewId
                    )
                )
                _uiState.update {
                    it.copy(
                        share = it.share.copy(
                            isSending = false,
                            sentChatId = chatId
                        )
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        share = it.share.copy(
                            isSending = false,
                            error = R.string.chat_send_error
                        )
                    )
                }
            }
        }
    }


    /**
     * Consulta la visibilidad de likes una sola vez por autor durante la carga del feed.
     */
    private suspend fun getAuthorsLikeVisibility(
        authorIds: Set<Int>
    ): Map<Int, Boolean> = coroutineScope {

        val missingIds = authorIds.filterNot {
            authorLikeVisibilityCache.containsKey(it)
        }

        val results = missingIds.map { authorId ->
            async {
                val hidden = try {
                    userPreferences
                        .getUserPreferences(authorId)
                        .hideLikeCounts
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Si no se puede confirmar la preferencia,
                    // no exponemos el contador.
                    true
                }

                authorId to hidden
            }
        }.awaitAll()

        results.forEach { (authorId, hidden) ->
            authorLikeVisibilityCache[authorId] = hidden
        }

        authorIds.associateWith { authorId ->
            authorLikeVisibilityCache[authorId] ?: true
        }
    }

    /**
     * Comprueba la privacidad de cada autor una sola vez durante la carga del feed.
     * Ante un error, considera la cuenta privada para no mostrar accidentalmente sus reseñas.
     */
    private suspend fun getAuthorsPrivacy(
        authorIds: Set<Int>
    ): Map<Int, Boolean> = coroutineScope {

        val missingIds = authorIds.filterNot {
            authorPrivacyCache.containsKey(it)
        }

        val results = missingIds.map { authorId ->
            async {
                val isPrivate = try {
                    userPreferences
                        .getUserPreferences(authorId)
                        .isPrivateAccount
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    true
                }

                authorId to isPrivate
            }
        }.awaitAll()

        results.forEach { (authorId, isPrivate) ->
            authorPrivacyCache[authorId] = isPrivate
        }

        authorIds.associateWith { authorId ->
            authorPrivacyCache[authorId] ?: true
        }
    }

}
