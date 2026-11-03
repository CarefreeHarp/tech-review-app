package com.example.devicersapp.ui.screens.review

import com.example.devicersapp.ui.models.withDisplayDate

import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.ui.models.ChatMessageDraft
import com.example.devicersapp.ui.models.ChatMessageType
import com.example.devicersapp.ui.models.ReviewShareState

import com.example.devicersapp.data.repository.CommentLikeRepository
import com.example.devicersapp.data.repository.CommentRepository
import com.example.devicersapp.data.repository.ReviewLikeRepository
import com.example.devicersapp.data.repository.ReviewRepository

import com.example.devicersapp.data.repository.UserRepository
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.devicersapp.ui.models.CommentDraft
import com.example.devicersapp.ui.models.CommentInfo
import com.example.devicersapp.ui.models.ReplyTarget
import com.example.devicersapp.ui.models.toReplyContent
import com.example.devicersapp.ui.models.toReviewContent
import com.example.devicersapp.ui.models.toProductContent
import com.example.devicersapp.R
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Obtiene y conserva el contenido y las acciones del detalle de una reseña. */
@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val chats: ChatRepository,
    private val articleReviews: ReviewRepository,
    private val users: UserRepository,
    private val reviewLikes: ReviewLikeRepository,
    private val commentLikes: CommentLikeRepository,
    private val comments: CommentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewState())
    val uiState: StateFlow<ReviewState> = _uiState

    private var loadJob: Job? = null

    /** ID numérico del usuario autenticado; identifica su like y no se muestra en pantalla. */
    private var currentUserId: Int? = null

    /** Carga la reseña solicitada, el producto asociado y si el usuario autenticado ya le dio like. */
    fun loadReview(reviewId: Int) {
        if (_uiState.value.deletionRequested) return
        loadJob?.cancel()
        _uiState.update { ReviewState(loading = true) }
        loadJob = viewModelScope.launch {
            try {
                val currentId = users.getAuthenticatedUser().id
                currentUserId = currentId
                val review = articleReviews.getReviewDetail(
                    reviewId,
                    currentId
                ).getOrThrow()
                val content = review.toReviewContent()
                _uiState.update {
                    ReviewState(
                        product = review.article.toProductContent(),
                        review = content,
                        canManage = review.review.userId == currentId,
                        replies = content.comments
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { ReviewState(error = R.string.review_load_error) }
            }
        }
    }

    /** Conserva la ruta local de navegación y carga su reseña desde el repositorio seleccionado. */
    fun loadLocalReview(reviewId: Int) {
        loadJob?.cancel()
        loadReview(reviewId)

    }

    /**
     * Da o quita el like de la reseña. El corazón cambia de inmediato y después adopta el estado
     * confirmado por la fuente de datos, o recupera el anterior si la escritura falla.
     */
    fun onLikeClick() {
        val current = _uiState.value
        val original = current.review ?: return
        val userId = currentUserId ?: return
        if (current.likeInProgress) return

        _uiState.update {
            it.copy(
                review = original.copy(
                    isLiked = !original.isLiked,
                    likes = if (original.isLiked) original.likes - 1 else original.likes + 1
                ),
                likeInProgress = true
            )
        }
        viewModelScope.launch {
            val result = reviewLikes.sendReviewLike(
                original.id,
                userId
            )
            _uiState.update { state ->
                // Si la pantalla recargó otra reseña mientras tanto, solo se libera el indicador.
                val shown = state.review?.takeIf { it.id == original.id }
                    ?: return@update state.copy(likeInProgress = false)
                val confirmed = result.fold(
                    onSuccess = { status ->
                        shown.copy(
                            isLiked = status.isLiked,
                            likes = status.likes
                        )
                    },
                    onFailure = {
                        shown.copy(
                            isLiked = original.isLiked,
                            likes = original.likes
                        )
                    }
                )
                state.copy(
                    review = confirmed,
                    likeInProgress = false
                )
            }
        }
    }

    /** Da o quita el like del comentario con confirmación remota y restauración si falla. */
    fun onCommentLikeClick(commentId: Int) {
        val current = _uiState.value
        val reviewId = current.review?.id ?: return
        val userId = currentUserId ?: return
        val original = current.replies.firstOrNull { it.id == commentId } ?: return
        if (commentId <= 0 || commentId in current.pendingCommentLikeIds) return
        updateCommentLike(
            commentId,
            !original.isLiked,
            (original.likes + if (original.isLiked) -1 else 1).coerceAtLeast(0),
            true
        )
        viewModelScope.launch {
            val result = commentLikes.sendCommentLike(
                reviewId,
                commentId,
                userId
            )
            if (_uiState.value.review?.id != reviewId) return@launch
            result.onSuccess {
                updateCommentLike(
                    commentId,
                    it.isLiked,
                    it.likes,
                    false
                )
            }
                .onFailure {
                    updateCommentLike(
                        commentId,
                        original.isLiked,
                        original.likes,
                        false
                    )
                    _uiState.update { it.copy(commentLikeError = R.string.review_comment_like_error) }
                }
        }
    }

    /** Aplica los valores al hilo y a la copia de comentarios del detalle sin alterar otras reacciones. */
    private fun updateCommentLike(
        commentId: Int,
        liked: Boolean,
        likes: Int,
        pending: Boolean
    ) {
        _uiState.update { state ->
            val replies = state.replies.map {
                if (it.id == commentId) it.copy(
                    isLiked = liked,
                    likes = likes
                ) else it
            }
            state.copy(
                replies = replies,
                review = state.review?.copy(comments = replies),
                commentLikeError = null,
                pendingCommentLikeIds = if (pending) state.pendingCommentLikeIds + commentId else state.pendingCommentLikeIds - commentId
            )
        }
    }

    /** Expone el menú únicamente para la reseña remota de la sesión actual. */
    fun setActionsMenuExpanded(expanded: Boolean) {
        _uiState.update { it.copy(actionsMenuExpanded = expanded && it.canManage && !it.deletionRequested) }
    }

    /** Autoriza la salida inmediata al perfil, que se encargará de completar la eliminación. */
    fun requestDeletion(): Int? {
        val current = _uiState.value
        val review = current.review ?: return null
        if (!current.canManage || current.isLocal ||
            current.deletionRequested
        ) return null
        _uiState.update {
            it.copy(
                deletionRequested = true,
                actionsMenuExpanded = false
            )
        }
        return review.id
    }

    /** Actualiza el texto escrito en el compositor de respuestas. */
    fun onReplyTextChange(replyText: String) {
        _uiState.update { currentState ->
            currentState.copy(replyText = replyText)
        }
    }

    /** Alterna la visibilidad de las respuestas asociadas a un comentario. */
    fun onViewAnswers(replyIndex: Int) {
        _uiState.update { currentState ->
            val isExpanded =
                currentState.expandedReplies[replyIndex] == true

            currentState.copy(
                expandedReplies = currentState.expandedReplies +
                    (replyIndex to !isExpanded)
            )
        }
    }

    /** Prepara el compositor para responder al comentario indicado en lugar de a la reseña. */
    fun onReplyToComment(commentId: Int) {
        _uiState.update { state ->
            // Los comentarios sin ID todavía no existen en la fuente de datos y no admiten respuestas.
            val comment = state.replies.firstOrNull { it.id == commentId && it.id > 0 }
            if (comment == null || state.replyInProgress) return@update state
            state.copy(replyTarget = ReplyTarget(comment.id, comment.authorName.orEmpty()), replyError = null)
        }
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
    /** Descarta la respuesta al comentario: el compositor se vacía y vuelve a responder a la reseña. */
    fun onCancelReply() {
        _uiState.update { state ->
            if (state.replyInProgress) state else state.copy(replyTarget = null, replyText = "", replyError = null)
        }
    }

    /**
     * Publica el texto del compositor como comentario de la reseña o como respuesta al comentario elegido.
     * Al confirmarse aparece en su lugar del hilo y el compositor se vacía; si falla, el texto y el
     * destino se conservan para intentarlo de nuevo.
     */
    fun onSendReply() {
        val current = _uiState.value
        val reviewId = current.review?.id ?: return
        val userId = currentUserId ?: return
        val body = current.replyText.trim()
        if (body.isEmpty() || current.replyInProgress) return
        val draft = CommentDraft(
            reviewId = reviewId,
            userId = userId,
            body = body,
            parentCommentId = current.replyTarget?.commentId
        )

        _uiState.update { it.copy(replyInProgress = true, replyError = null) }
        viewModelScope.launch {
            val result = comments.createComment(draft)
            _uiState.update { state ->
                // Si la pantalla recargó otra reseña mientras tanto, solo se libera el indicador.
                if (state.review?.id != reviewId) return@update state.copy(replyInProgress = false)
                result.fold(
                    onSuccess = { comment ->
                        state.withPublishedComment(comment).copy(
                            replyText = "",
                            replyTarget = null,
                            replyInProgress = false
                        )
                    },
                    onFailure = { state.copy(replyInProgress = false, replyError = R.string.review_reply_error) }
                )
            }
        }
    }

    /**
     * Agrega el comentario publicado al hilo sin volver a consultarlo. Un comentario a la reseña es el más
     * reciente del primer nivel y va al final. Una respuesta va al final de la rama de su comentario, un
     * nivel más adentro, y esa rama queda desplegada para que la respuesta se vea.
     */
    private fun ReviewState.withPublishedComment(comment: CommentInfo): ReviewState {
        val parentIndex = replies.indexOfFirst { it.id == comment.parentCommentId }
        if (comment.parentCommentId == null || parentIndex < 0) {
            val updatedReplies = replies + comment.toReplyContent()
            return copy(replies = updatedReplies, review = review?.copy(comments = updatedReplies))
        }

        val parentDepth = replies[parentIndex].depth
        // La rama termina antes de la primera respuesta del mismo nivel que el comentario, o de uno superior.
        val insertIndex = (parentIndex + 1 until replies.size)
            .firstOrNull { replies[it].depth <= parentDepth } ?: replies.size
        val updatedReplies = replies.toMutableList().apply {
            add(insertIndex, comment.toReplyContent(depth = parentDepth + 1))
        }
        // Las ramas desplegadas se guardan por posición: las que quedan después de la respuesta se corren un lugar.
        val updatedExpanded = expandedReplies
            .mapKeys { (index, _) -> if (index >= insertIndex) index + 1 else index } + (parentIndex to true)
        return copy(
            replies = updatedReplies,
            review = review?.copy(comments = updatedReplies),
            expandedReplies = updatedExpanded
        )
    }
}
