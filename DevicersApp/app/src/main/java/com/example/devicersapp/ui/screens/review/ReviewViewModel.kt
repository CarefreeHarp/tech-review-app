package com.example.devicersapp.ui.screens.review

import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.CommentLikeRepository
import com.example.devicersapp.data.repository.CommentRepository
import com.example.devicersapp.data.repository.ReliabilityRepository
import com.example.devicersapp.data.repository.ReviewBookmarkRepository
import com.example.devicersapp.data.repository.ReviewDislikeRepository
import com.example.devicersapp.data.repository.ReviewLikeRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.ChatMessageDraft
import com.example.devicersapp.ui.models.ChatMessageType
import com.example.devicersapp.ui.models.CommentDraft
import com.example.devicersapp.ui.models.CommentInfo
import com.example.devicersapp.ui.models.ReplyContent
import com.example.devicersapp.ui.models.ReplyTarget
import com.example.devicersapp.ui.models.ReviewShareState
import com.example.devicersapp.ui.models.isBirthdayToday
import com.example.devicersapp.ui.models.toProductContent
import com.example.devicersapp.ui.models.toReplyContent
import com.example.devicersapp.ui.models.toReviewContent
import com.example.devicersapp.ui.models.withDisplayDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.net.Uri
import com.example.devicersapp.data.repository.SuperlikeRepository
import com.example.devicersapp.data.repository.UserPreferencesRepository

/** Obtiene y conserva el contenido y las acciones del detalle de una reseña. */
@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val chats: ChatRepository,
    private val articleReviews: ReviewRepository,
    private val users: UserRepository,
    private val reviewLikes: ReviewLikeRepository,
    private val reviewBookmarks: ReviewBookmarkRepository,
    private val commentLikes: CommentLikeRepository,
    private val comments: CommentRepository,
    private val reviewDislikes: ReviewDislikeRepository,
    private val reliability: ReliabilityRepository,
    private val superlikes: SuperlikeRepository,
    private val userPreferences: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewState())
    val uiState: StateFlow<ReviewState> = _uiState

    private var loadJob: Job? = null
    private var superlikeBalanceJob: Job? = null
    private var superlikePaymentJob: Job? = null
    private var currentUserId: Int? = null

    /** Actualiza la distribución sin recargar datos ni descartar interacciones en curso. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 1f
                    AppWindowSize.Large -> 0.7f
                }
            )
        }
    }

    /** Abre la recarga y consulta los paquetes y el saldo del perfil autenticado. */
    fun openSuperlikes() {
        superlikeBalanceJob?.cancel()
        _uiState.update {
            it.copy(
                superlikeDialogVisible = true,
                superlikeInProgress = true,
                superlikeBalanceLoaded = false,
                superlikeError = false
            )
        }
        superlikeBalanceJob = viewModelScope.launch {
            try {
                superlikes.observeBalance().collect { balance ->
                    _uiState.update { it.copy(superlikeBalance = balance, superlikeBalanceLoaded = true) }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeError = true) }
            }
        }
        viewModelScope.launch {
            try {
                val packages = superlikes.packages()
                val reviewId = requireNotNull(_uiState.value.review?.id)
                val alreadyGiven = superlikes.hasSuperlike(reviewId)
                val count = superlikes.superlikeCount(reviewId)
                _uiState.update {
                    it.copy(
                        superlikePackages = packages,
                        alreadySuperliked = alreadyGiven,
                        superlikeCount = count,
                        superlikeInProgress = false
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeInProgress = false, superlikeError = true) }
            }
        }
    }

    /** Prepara el checkout en el servidor y publica su dirección para que la vista la abra. */
    fun purchaseSuperlikes(packageId: String) {
        if (_uiState.value.superlikeInProgress) return
        _uiState.update { it.copy(superlikeInProgress = true, superlikeError = false) }
        viewModelScope.launch {
            try {
                val payment = superlikes.prepare(packageId)
                val reference = payment.reference
                superlikePaymentJob?.cancel()
                _uiState.update { it.copy(superlikePaymentStatus = "pending") }
                superlikePaymentJob = viewModelScope.launch {
                    try {
                        superlikes.observePayment(reference).collect { status ->
                            _uiState.update { it.copy(superlikePaymentStatus = status) }
                        }
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        _uiState.update { it.copy(superlikeError = true) }
                    }
                }
                val url = Uri.parse("https://checkout.wompi.co/p/").buildUpon()
                    .appendQueryParameter("public-key", payment.publicKey)
                    .appendQueryParameter("currency", payment.currency)
                    .appendQueryParameter("amount-in-cents", payment.amountInCents.toString())
                    .appendQueryParameter("reference", reference)
                    .appendQueryParameter("signature:integrity", payment.signature)
                    .build().toString()
                _uiState.update { it.copy(checkoutUrl = url, superlikeInProgress = false) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeInProgress = false, superlikeError = true) }
            }
        }
    }

    /** Una transacción del servidor impide gastar dos veces o repetir la reacción. */
    fun giveSuperlike() {
        val reviewId = _uiState.value.review?.id ?: return
        if (_uiState.value.superlikeInProgress) return
        _uiState.update { it.copy(superlikeInProgress = true, superlikeError = false) }
        viewModelScope.launch {
            try {
                val balance = superlikes.give(reviewId)
                _uiState.update {
                    it.copy(
                        superlikeBalance = balance,
                        alreadySuperliked = true,
                        isDisliked = false,
                        dislikes = if (it.isDisliked) (it.dislikes - 1).coerceAtLeast(0) else it.dislikes,
                        superlikeCount = it.superlikeCount + 1,
                        superlikeInProgress = false,
                        superlikeDialogVisible = false
                    )
                }
                superlikeBalanceJob?.cancel()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeInProgress = false, superlikeError = true) }
            }
        }
    }

    fun closeSuperlikes() {
        superlikeBalanceJob?.cancel()
        _uiState.update { it.copy(superlikeDialogVisible = false) }
    }
    fun clearCheckoutUrl() = _uiState.update { it.copy(checkoutUrl = null) }

    /** Informa el fallo si Android no dispone de un navegador para abrir el pago. */
    fun onCheckoutOpenFailed() {
        _uiState.update { it.copy(checkoutUrl = null, superlikeError = true) }
    }

    /** Verificación del usuario autenticado; se aplica a los comentarios que publica sin recargar el hilo. */
    private var currentUserIsVerified = false

    /** Cumpleaños del usuario autenticado; como la palomita, se aplica a sus comentarios nuevos sin recargar. */
    private var currentUserIsBirthday = false

    /** Carga la reseña, el producto, su estado de guardado y las interacciones del usuario. */
    fun loadReview(reviewId: Int) = load(reviewId, refreshing = false)

    /**
     * Recarga la reseña y sus comentarios al deslizar hacia abajo. Conserva el texto que se está
     * escribiendo y las ramas que estaban abiertas; no se permite mientras se publica o se elimina algo.
     */
    fun onRefresh() {
        val current = _uiState.value
        val reviewId = current.review?.id ?: return
        if (current.loading || current.refreshing || current.isLocal || current.replyInProgress ||
            current.commentDeletionInProgress || current.deletionRequested
        ) return
        load(reviewId, refreshing = true)
    }

    private fun load(reviewId: Int, refreshing: Boolean) {
        if (_uiState.value.deletionRequested) return
        loadJob?.cancel()
        _uiState.update {
            if (refreshing) {
                it.copy(refreshing = true, refreshError = null)
            } else {
                ReviewState(
                    windowSize = it.windowSize,
                    contentWidthFraction = it.contentWidthFraction,
                    loading = true
                )
            }
        }
        loadJob = viewModelScope.launch {
            try {
                val currentUser = users.getAuthenticatedUser()
                val currentId = currentUser.id
                currentUserId = currentId
                currentUserIsVerified = currentUser.isEmailVerified || currentUser.isAdmin
                currentUserIsBirthday = isBirthdayToday(currentUser.birthDate)
                val review = articleReviews.getReviewDetail(
                    reviewId,
                    currentId
                ).getOrThrow()

                // Consultar las preferencias del autor de la reseña, no las del usuario que la está visualizando.
                val hideLikeCounts = try {
                    review.review.userId?.let { authorId ->
                        userPreferences.getUserPreferences(authorId).hideLikeCounts
                    } ?: false
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    // Si no podemos confirmar la configuración, evitamos mostrar accidentalmente el contador.
                    true
                }

                // Convertir la reseña al modelo de presentación, conservando el número real de likes.
                val content = review.toReviewContent().copy(
                    hideLikeCounts = hideLikeCounts
                )

                // Comprobamos si esta reseña está en los guardados del usuario
                val isSaved = try {
                    reviewBookmarks.getReviewBookmarks(currentId).any { it.reviewId == reviewId }
                } catch (e: Exception) {
                    false
                }

                val replies = content.comments.withDeletePermission(currentId)
                _uiState.update {
                    // En una carga normal el estado ya viene limpio; en una recarga se conserva lo escrito.
                    it.copy(
                        loading = false,
                        refreshing = false,
                        product = review.article.toProductContent(),
                        review = content,
                        canManage = review.review.userId == currentId,
                        // El autor conserva su propio flujo; el administrador solo modera reseñas ajenas.
                        canModerate = currentUser.isAdmin && review.review.userId != currentId,
                        replies = replies,
                        expandedReplies = it.expandedRepliesFor(replies),
                        // Si el comentario al que se respondía ya no está, la respuesta pasa a la reseña.
                        replyTarget = it.replyTarget?.takeIf { target ->
                            replies.any { reply -> reply.id == target.commentId && !reply.isDeleted }
                        },
                        isBookmarked = isSaved
                    )
                }
                loadDislikesAndReliability(reviewId, currentId)
                try {
                    val count = superlikes.superlikeCount(reviewId)
                    val given = superlikes.hasSuperlike(reviewId)
                    _uiState.update { state ->
                        if (state.review?.id != reviewId) state else state.copy(
                            superlikeCount = count,
                            alreadySuperliked = given
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    // El fallo de la reacción no debe ocultar el contenido de la reseña.
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    if (refreshing) {
                        // Un fallo al recargar conserva la reseña visible y solo avisa junto al compositor.
                        it.copy(refreshing = false, refreshError = R.string.review_refresh_error)
                    } else {
                        ReviewState(
                            windowSize = it.windowSize,
                            contentWidthFraction = it.contentWidthFraction,
                            error = R.string.review_load_error
                        )
                    }
                }
            }
        }
    }

    /**
     * Carga el dislike del usuario y la confiabilidad de la reseña (adicional 13). Va aparte de la
     * carga principal: si falla, la reseña se sigue mostrando sin esos datos.
     */
    private fun loadDislikesAndReliability(reviewId: Int, userId: Int) {
        viewModelScope.launch {
            reviewDislikes.getDislikeStatus(reviewId, userId).onSuccess { status ->
                _uiState.update { state ->
                    if (state.review?.id != reviewId) state
                    else state.copy(isDisliked = status.isDisliked, dislikes = status.dislikes)
                }
            }
            reliability.getReviewReliability(reviewId).onSuccess { info ->
                _uiState.update { state ->
                    if (state.review?.id != reviewId) state else state.copy(reliability = info)
                }
            }
        }
    }

    /**
     * Da o quita el dislike de la reseña con confirmación remota. Like y dislike se excluyen:
     * si la reseña tenía like, primero se quita con el mismo flujo del botón de like.
     */
    fun onDislikeClick() {
        val current = _uiState.value
        val review = current.review ?: return
        val userId = currentUserId ?: return
        if (current.dislikeInProgress || current.likeInProgress) return
        val wasDisliked = current.isDisliked
        _uiState.update {
            it.copy(
                isDisliked = !wasDisliked,
                dislikes = (current.dislikes + if (wasDisliked) -1 else 1).coerceAtLeast(0),
                dislikeInProgress = true
            )
        }
        viewModelScope.launch {
            val result = reviewDislikes.sendReviewDislike(review.id, userId)
            if (result.isSuccess && !wasDisliked && review.isLiked) {
                reviewLikes.sendReviewLike(review.id, userId).onSuccess { status ->
                    _uiState.update { state ->
                        state.copy(review = state.review?.copy(isLiked = status.isLiked, likes = status.likes))
                    }
                }
            }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { status ->
                        state.copy(
                            isDisliked = status.isDisliked,
                            dislikes = status.dislikes,
                            dislikeInProgress = false
                        )
                    },
                    onFailure = {
                        state.copy(
                            isDisliked = wasDisliked,
                            dislikes = current.dislikes,
                            dislikeInProgress = false
                        )
                    }
                )
            }
        }
    }

    fun loadLocalReview(reviewId: Int) {
        loadJob?.cancel()
        loadReview(reviewId)
    }

    /** Alterna el guardado en Firestore de forma optimista. */
    fun onBookmarkClick() {
        val reviewId = _uiState.value.review?.id ?: return
        val userId = currentUserId ?: return
        val previousState = _uiState.value.isBookmarked
        val newState = !previousState

        _uiState.update { it.copy(isBookmarked = newState) }

        viewModelScope.launch {
            reviewBookmarks.toggleReviewBookmark(userId, reviewId)
                .onSuccess { confirmedState ->
                    _uiState.update { it.copy(isBookmarked = confirmedState) }
                }
                .onFailure {
                    _uiState.update { it.copy(isBookmarked = previousState) }
                }
        }
    }

    /** Da o quita el like de la reseña con confirmación remota. */
    fun onLikeClick() {
        val current = _uiState.value
        val original = current.review ?: return
        val userId = currentUserId ?: return
        if (current.likeInProgress || current.dislikeInProgress) return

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
            // Like y dislike se excluyen: al dar like se quita primero el dislike.
            if (!original.isLiked && _uiState.value.isDisliked) {
                reviewDislikes.sendReviewDislike(original.id, userId).onSuccess { status ->
                    _uiState.update { it.copy(isDisliked = status.isDisliked, dislikes = status.dislikes) }
                }
            }
            val result = reviewLikes.sendReviewLike(
                original.id,
                userId
            )
            _uiState.update { state ->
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

    fun onCommentLikeClick(commentId: Int) {
        val current = _uiState.value
        val reviewId = current.review?.id ?: return
        val userId = currentUserId ?: return
        val original = current.replies.firstOrNull { it.id == commentId && !it.isDeleted } ?: return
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
            }.onFailure {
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

    fun setActionsMenuExpanded(expanded: Boolean) {
        _uiState.update {
            it.copy(actionsMenuExpanded = expanded && (it.canManage || it.canModerate) && !it.deletionRequested)
        }
    }

    /**
     * Elimina lógicamente una reseña ajena; solo está disponible para administradores. A diferencia del autor,
     * que borra desde su perfil, el administrador elimina en el sitio y luego sale del detalle.
     */
    fun deleteAsAdmin(onDeleted: () -> Unit) {
        val current = _uiState.value
        val review = current.review ?: return
        if (!current.canModerate || current.isLocal || current.deletionRequested) return
        _uiState.update {
            it.copy(
                deletionRequested = true,
                actionsMenuExpanded = false,
                moderationError = null
            )
        }
        viewModelScope.launch {
            if (articleReviews.deleteReview(review.id).isSuccess) {
                onDeleted()
            } else {
                _uiState.update {
                    it.copy(
                        deletionRequested = false,
                        moderationError = R.string.review_delete_error
                    )
                }
            }
        }
    }

    fun requestDeletion(): Int? {
        val current = _uiState.value
        val review = current.review ?: return null
        if (!current.canManage || current.isLocal || current.deletionRequested) return null
        _uiState.update {
            it.copy(
                deletionRequested = true,
                actionsMenuExpanded = false
            )
        }
        return review.id
    }

    fun onReplyTextChange(replyText: String) {
        _uiState.update { it.copy(replyText = replyText) }
    }

    fun onViewAnswers(replyIndex: Int) {
        _uiState.update { currentState ->
            val isExpanded = currentState.expandedReplies[replyIndex] == true
            currentState.copy(
                expandedReplies = currentState.expandedReplies + (replyIndex to !isExpanded)
            )
        }
    }

    /**
     * Traslada las ramas abiertas al hilo recargado. expandedReplies usa posiciones, que cambian si
     * llegan o se retiran comentarios, así que se pasa por el ID de cada comentario.
     */
    private fun ReviewState.expandedRepliesFor(newReplies: List<ReplyContent>): Map<Int, Boolean> {
        val expandedIds = expandedReplies.filterValues { it }.keys
            .mapNotNull { index -> replies.getOrNull(index)?.id }
            .toSet()
        return newReplies.withIndex()
            .filter { (_, reply) -> reply.id in expandedIds }
            .associate { (index, _) -> index to true }
    }

    /** Solo el autor puede retirar sus comentarios; un marcador ya retirado no ofrece la acción. */
    private fun List<ReplyContent>.withDeletePermission(userId: Int): List<ReplyContent> =
        map { it.copy(canDelete = !it.isDeleted && it.id > 0 && it.authorId == userId.toString()) }

    /** Abre la confirmación para eliminar un comentario propio. */
    fun onDeleteCommentClick(commentId: Int) {
        _uiState.update { state ->
            val comment = state.replies.firstOrNull { it.id == commentId }
            if (comment?.canDelete != true || state.commentDeletionInProgress) return@update state
            state.copy(commentPendingDeletion = commentId, commentDeleteError = null)
        }
    }

    /** Cierra la confirmación sin eliminar; no se permite mientras la eliminación está en curso. */
    fun onDismissDeleteComment() {
        _uiState.update { state ->
            if (state.commentDeletionInProgress) state else state.copy(commentPendingDeletion = null)
        }
    }

    /** Retira el comentario confirmado y actualiza el hilo sin recargar la reseña. */
    fun onConfirmDeleteComment() {
        val current = _uiState.value
        val reviewId = current.review?.id ?: return
        val userId = currentUserId ?: return
        val commentId = current.commentPendingDeletion ?: return
        if (current.commentDeletionInProgress) return
        _uiState.update { it.copy(commentDeletionInProgress = true, commentDeleteError = null) }
        viewModelScope.launch {
            val result = comments.deleteComment(reviewId, commentId, userId)
            _uiState.update { state ->
                if (state.review?.id != reviewId) return@update state.copy(commentDeletionInProgress = false)
                result.fold(
                    onSuccess = {
                        state.withoutComment(commentId).copy(
                            commentPendingDeletion = null,
                            commentDeletionInProgress = false,
                            // Si se estaba respondiendo al comentario retirado, la respuesta ya no tiene destino.
                            replyTarget = state.replyTarget?.takeUnless { it.commentId == commentId }
                        )
                    },
                    onFailure = {
                        state.copy(
                            commentPendingDeletion = null,
                            commentDeletionInProgress = false,
                            commentDeleteError = R.string.review_comment_delete_error
                        )
                    }
                )
            }
        }
    }

    /**
     * Quita el comentario del hilo igual que lo haría una recarga: con respuestas queda como marcador;
     * sin ellas desaparece, y si su padre era un marcador que se queda sin respuestas, también se retira.
     * Como expandedReplies usa posiciones, cada retiro desplaza las claves posteriores.
     */
    private fun ReviewState.withoutComment(commentId: Int): ReviewState {
        val updated = replies.toMutableList()
        var expanded = expandedReplies
        var index = updated.indexOfFirst { it.id == commentId }
        if (index < 0) return this
        if (updated.hasNestedReplies(index)) {
            updated[index] = updated[index].copy(
                isDeleted = true,
                canDelete = false,
                authorName = null,
                authorImageUrl = null,
                body = null,
                likes = 0,
                isLiked = false,
                authorIsVerified = false,
                authorIsBirthday = false
            )
        } else {
            while (index >= 0) {
                val parentIndex = updated.parentIndexOf(index)
                updated.removeAt(index)
                val removedIndex = index
                expanded = expanded.filterKeys { it != removedIndex }
                    .mapKeys { (key, _) -> if (key > removedIndex) key - 1 else key }
                index = parentIndex?.takeIf { updated[it].isDeleted && !updated.hasNestedReplies(it) } ?: -1
            }
        }
        return copy(replies = updated, review = review?.copy(comments = updated), expandedReplies = expanded)
    }

    /** Indica si justo debajo del comentario empieza una rama de respuestas suyas. */
    private fun List<ReplyContent>.hasNestedReplies(index: Int): Boolean =
        getOrNull(index + 1)?.let { it.depth > this[index].depth } == true

    /** Busca hacia arriba el comentario al que responde el de la posición indicada. */
    private fun List<ReplyContent>.parentIndexOf(index: Int): Int? {
        val depth = this[index].depth
        if (depth == 0) return null
        return (index - 1 downTo 0).firstOrNull { this[it].depth == depth - 1 }
    }

    fun onReplyToComment(commentId: Int) {
        _uiState.update { state ->
            val comment = state.replies.firstOrNull { it.id == commentId && it.id > 0 && !it.isDeleted }
            if (comment == null || state.replyInProgress) return@update state
            state.copy(replyTarget = ReplyTarget(comment.id, comment.authorName.orEmpty()), replyError = null)
        }
    }

    private var shareJob: Job? = null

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
                                chats = records.filter { it.chat.deletedAccount == null }.map { chat -> chat.withDisplayDate() },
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

    fun shareReviewTo(chatId: String) {
        val share = _uiState.value.share
        val reviewId = share.reviewId ?: return
        if (share.isSending || share.chats.none { it.chat.id == chatId && it.chat.deletedAccount == null }) return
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

    fun onCancelReply() {
        _uiState.update { state ->
            if (state.replyInProgress) state else state.copy(replyTarget = null, replyText = "", replyError = null)
        }
    }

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

    private fun ReviewState.withPublishedComment(comment: CommentInfo): ReviewState {
        val parentIndex = replies.indexOfFirst { it.id == comment.parentCommentId }
        if (comment.parentCommentId == null || parentIndex < 0) {
            // El comentario recién publicado es del usuario actual, así que puede retirarlo.
            val updatedReplies = replies + comment.toReplyContent(
                authorIsVerified = currentUserIsVerified,
                authorIsBirthday = currentUserIsBirthday
            ).copy(canDelete = true)
            return copy(replies = updatedReplies, review = review?.copy(comments = updatedReplies))
        }

        val parentDepth = replies[parentIndex].depth
        val insertIndex = (parentIndex + 1 until replies.size)
            .firstOrNull { replies[it].depth <= parentDepth } ?: replies.size
        val updatedReplies = replies.toMutableList().apply {
            add(
                insertIndex,
                comment.toReplyContent(
                    depth = parentDepth + 1,
                    authorIsVerified = currentUserIsVerified,
                    authorIsBirthday = currentUserIsBirthday
                ).copy(canDelete = true)
            )
        }
        val updatedExpanded = expandedReplies
            .mapKeys { (index, _) -> if (index >= insertIndex) index + 1 else index } + (parentIndex to true)
        return copy(
            replies = updatedReplies,
            review = review?.copy(comments = updatedReplies),
            expandedReplies = updatedExpanded
        )
    }
}
