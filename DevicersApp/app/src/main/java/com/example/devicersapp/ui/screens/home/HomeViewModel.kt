package com.example.devicersapp.ui.screens.home

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.withDisplayDate

import com.example.devicersapp.data.config.BackendConfig
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.NotificationRepository
import com.example.devicersapp.ui.models.ChatMessageDraft
import com.example.devicersapp.ui.models.ChatMessageType
import com.example.devicersapp.ui.models.ReviewShareState

import com.example.devicersapp.data.repository.ReviewDislikeRepository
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
import com.example.devicersapp.ui.models.ReviewDislikeStatus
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
import com.example.devicersapp.data.repository.CelebrationRepository
import com.example.devicersapp.ui.models.UserInfo
import com.example.devicersapp.ui.models.isBirthday
import java.time.LocalDate

/** Conserva y modifica el estado de la pantalla principal. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val articleReviews: ReviewRepository,
    private val users: UserRepository,
    private val reviewLikes: ReviewLikeRepository,
    private val reviewDislikes: ReviewDislikeRepository,
    private val reviewBookmarks: ReviewBookmarkRepository, // <- AQUÍ SE DECLARA
    private val notifications: NotificationRepository,
    private val chats: ChatRepository,
    private val follows: FollowRepository,
    private val celebrations: CelebrationRepository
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
    private var savedReviewIds: Set<Int> = emptySet()

    /** Muestra la confirmación después de regresar de una solicitud guardada. */
    fun showProductRequestConfirmation() {
        _uiState.update { it.copy(showProductRequestConfirmation = true) }
    }

    /** Cierra la confirmación para permitir el uso de Inicio. */
    fun dismissProductRequestConfirmation() {
        _uiState.update { it.copy(showProductRequestConfirmation = false) }
    }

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
        // Va primero: no depende de la red, así que el adorno aparece aunque el feed tarde o falle.
        checkHoliday()
        loadFeed()
        if (BackendConfig.USE_FIRESTORE) checkNotifications()
    }

    /**
     * Recalcula la festividad con la fecha del teléfono cada vez que el Home vuelve a primer plano,
     * así que cambiar la fecha en Ajustes se refleja al regresar a la app sin cerrarla.
     * La lluvia de adornos solo se pide la primera vez desde que se abrió la app.
     */
    private fun checkHoliday() {
        val holiday = celebrations.currentHoliday(LocalDate.now())
        val shouldPlay = holiday != null && !celebrations.wasHolidayAnimationPlayed()
        if (shouldPlay) celebrations.markHolidayAnimationPlayed()
        _uiState.update {
            it.copy(
                holiday = holiday,
                // Una lluvia en curso no se interrumpe al volver; una ya terminada no se repite.
                playHolidayAnimation = it.playHolidayAnimation || shouldPlay
            )
        }
    }

    /** Retira la lluvia de adornos al terminar, para que no se repita al volver al Home. */
    fun onHolidayAnimationFinished() {
        _uiState.update { it.copy(playHolidayAnimation = false) }
    }

    /** Cuenta las notificaciones sin ver al entrar a Home o recargar, sin sustituir el número si falla la red. */
    private fun checkNotifications() {
        viewModelScope.launch {
            try {
                val pending = notifications.countUnseenNotifications(users.getAuthenticatedUser())
                _uiState.update {
                    it.copy(
                        unseenNotificationCount = pending,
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

    /** Recarga el feed al deslizar hacia abajo; también revisa si llegaron notificaciones nuevas. */
    fun onRefresh() {
        val current = _uiState.value
        if (current.isLoading || current.isRefreshing) return
        if (BackendConfig.USE_FIRESTORE) checkNotifications()
        loadFeed(refreshing = true)
    }

    /**
     * Reinicia el cursor al entrar al feed o cambiar de pestaña. En una recarga por deslizamiento no se
     * vacía el feed ni se muestra el esqueleto: las reseñas actuales se reemplazan al llegar las nuevas.
     */
    private fun loadFeed(refreshing: Boolean = false) {
        loadJob?.cancel()
        pageJob?.cancel()
        recentJob?.cancel()
        reviewCursor = null
        hasMoreSourceReviews = true
        _uiState.update {
            if (refreshing) {
                it.copy(
                    isRefreshing = true,
                    isLoadingMore = false,
                    loadMoreError = null,
                    errorMessageResId = null
                )
            } else {
                it.copy(
                    isLoading = true,
                    isRefreshing = false,
                    isLoadingMore = false,
                    hasMoreReviews = false,
                    loadMoreError = null,
                    errorMessageResId = null,
                    feedReviews = emptyList(),
                    allFeedReviews = emptyList(),
                    dislikeStatuses = emptyMap()
                )
            }
        }
        loadJob = viewModelScope.launch {
            try {
                val user = users.getAuthenticatedUser()
                val userId = user.id
                currentUserId = userId
                checkBirthdayGreeting(user)
                savedReviewIds = try {
                    reviewBookmarks.getReviewBookmarks(userId).map { it.reviewId }.toSet()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptySet()
                }
                followedAuthorIds = if (_uiState.value.isForYouSelected) null else follows.getFollowedUserIds(userId)
                if (followedAuthorIds?.isEmpty() == true) hasMoreSourceReviews = false
                fetchMoreReviews(userId, replace = refreshing)
                _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
                followedAuthorIds?.let(::observeRecentReviews)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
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
        if (current.isLoading || current.isRefreshing || current.isLoadingMore || !current.hasMoreReviews) return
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

    /** @param replace Sustituye el feed visible en vez de añadir la página; lo usa la recarga por deslizamiento. */
    private suspend fun fetchMoreReviews(userId: Int, replace: Boolean = false) {
        val records = mutableListOf<ReviewInfo>()
        var cursor = reviewCursor
        var hasMore = hasMoreSourceReviews
        while (hasMore && records.size < 10) {
            val page = followedAuthorIds?.let { articleReviews.getReviewsPageByUsers(it, cursor) }
                ?: articleReviews.getReviewPage(null, cursor)
            hasMore = page.size == 10
            for ((index, review) in page.withIndex()) {
                cursor = ReviewCursor(review.createdAt, review.id)
                if (review.isActive && (followedAuthorIds == null || review.userId in followedAuthorIds.orEmpty())) {
                    records += review
                }
                if (records.size == 10) {
                    hasMore = hasMore || index < page.lastIndex
                    break
                }
            }
        }
        val feed = articleReviews.getFeedPage(records, userId).map {
            it.copy(isBookmarked = it.reviewId in savedReviewIds)
        }
        reviewCursor = cursor
        hasMoreSourceReviews = hasMore
        _uiState.update {
            val combined = if (replace) feed else it.allFeedReviews + feed
            it.copy(
                allFeedReviews = combined,
                feedReviews = combined,
                // Al reemplazar, los dislikes previos se descartan; las consultas de abajo traen los actuales.
                dislikeStatuses = if (replace) emptyMap() else it.dislikeStatuses,
                hasMoreReviews = hasMore,
                isLoadingMore = false,
                loadMoreError = null
            )
        }
        // Cada consulta es independiente: un fallo no impide mostrar el resto del feed.
        feed.forEach { review ->
            viewModelScope.launch {
                reviewDislikes.getDislikeStatus(review.reviewId, userId).onSuccess { status ->
                    _uiState.update { current ->
                        if (current.allFeedReviews.none { it.reviewId == review.reviewId } ||
                            review.reviewId in current.pendingLikeReviewIds
                        ) current else current.copy(
                            dislikeStatuses = current.dislikeStatuses + (review.reviewId to status)
                        )
                    }
                }
            }
        }
    }

    /**
     * Muestra el saludo si hoy es el cumpleaños del usuario, o si el administrador lo simula en este teléfono,
     * y todavía no lo cerró hoy. La fecha es la del teléfono, con su zona horaria.
     */
    private fun checkBirthdayGreeting(user: UserInfo) {
        val today = LocalDate.now()
        val isCelebrating = isBirthday(user.birthDate, today) || celebrations.isBirthdayPreviewEnabled()
        val shouldGreet = isCelebrating && !celebrations.wasBirthdayGreetingShown(user.id, today)
        _uiState.update { it.copy(birthdayGreetingUsername = if (shouldGreet) user.username else null) }
    }

    /** Cierra el saludo y lo recuerda en este teléfono, para no repetirlo hasta el próximo cumpleaños. */
    fun onBirthdayGreetingDismiss() {
        currentUserId?.let { celebrations.markBirthdayGreetingShown(it, LocalDate.now()) }
        _uiState.update { it.copy(birthdayGreetingUsername = null) }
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
        if (reviewId in current.pendingLikeReviewIds || reviewId !in current.dislikeStatuses) return
        val original = current.allFeedReviews.firstOrNull { it.reviewId == reviewId } ?: return

        updateLike(
            reviewId = reviewId,
            isLiked = !original.isLiked,
            likes = if (original.isLiked) original.likes - 1 else original.likes + 1,
            isPending = true
        )
        viewModelScope.launch {
            val dislike = current.dislikeStatuses[reviewId]
            if (!original.isLiked && dislike?.isDisliked == true) {
                val result = reviewDislikes.sendReviewDislike(reviewId, userId)
                if (result.isFailure) {
                    updateLike(reviewId, original.isLiked, original.likes, isPending = false)
                    return@launch
                }
                updateDislike(reviewId, result.getOrThrow())
            }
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

    /** Da o quita el dislike y retira primero un like existente. */
    fun onDislikeClick(reviewId: Int) {
        val userId = currentUserId ?: return
        val current = _uiState.value
        if (reviewId in current.pendingLikeReviewIds) return
        val review = current.allFeedReviews.firstOrNull { it.reviewId == reviewId } ?: return
        val original = current.dislikeStatuses[reviewId] ?: return
        _uiState.update { it.copy(pendingLikeReviewIds = it.pendingLikeReviewIds + reviewId) }
        viewModelScope.launch {
            if (!original.isDisliked && review.isLiked) {
                val result = reviewLikes.sendReviewLike(reviewId, userId)
                if (result.isFailure) {
                    _uiState.update { it.copy(pendingLikeReviewIds = it.pendingLikeReviewIds - reviewId) }
                    return@launch
                }
                val like = result.getOrThrow()
                updateLike(reviewId, like.isLiked, like.likes, isPending = true)
            }
            reviewDislikes.sendReviewDislike(reviewId, userId).onSuccess { status ->
                updateDislike(reviewId, status)
            }
            _uiState.update { it.copy(pendingLikeReviewIds = it.pendingLikeReviewIds - reviewId) }
        }
    }

    /** Guarda el resultado confirmado sin alterar las demás reseñas. */
    private fun updateDislike(reviewId: Int, status: ReviewDislikeStatus) {
        _uiState.update { current ->
            current.copy(dislikeStatuses = current.dislikeStatuses + (reviewId to status))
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
}
