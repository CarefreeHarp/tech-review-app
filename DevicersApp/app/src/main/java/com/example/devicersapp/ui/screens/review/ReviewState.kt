package com.example.devicersapp.ui.screens.review

import androidx.annotation.StringRes
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.SuperlikePackage
import com.example.devicersapp.ui.models.ReviewShareState

import com.example.devicersapp.ui.models.ProductContent
import com.example.devicersapp.ui.models.ReplyContent
import com.example.devicersapp.ui.models.ReplyTarget
import com.example.devicersapp.ui.models.ReviewContent
import com.example.devicersapp.ui.models.ReviewReliabilityInfo

/**
 * Representa el estado visible del detalle de una reseña.
 *
 * @param likeInProgress Indica que el like de la reseña se está guardando; ignora toques repetidos.
 * @param replyInProgress Indica que el comentario escrito se está publicando; bloquea el compositor.
 * @param replyError Mensaje que se muestra cuando no se pudo publicar el comentario.
 * @param replyTarget Comentario al que se está respondiendo, o null cuando se responde a la reseña.
 * @param isDisliked Indica si el usuario dio dislike a la reseña.
 * @param dislikes Cantidad de dislikes de la reseña.
 * @param dislikeInProgress Indica que el dislike se está guardando; ignora toques repetidos.
 * @param reliability Confiabilidad de la reseña; nula si aún no se ha calculado.
 * @param canModerate Indica que quien la ve es administrador y la reseña es ajena, por lo que puede eliminarla.
 * @param moderationError Error de la eliminación hecha como administrador; la reseña sigue visible.
 * @param commentPendingDeletion Comentario propio cuya eliminación espera confirmación en el diálogo.
 * @param commentDeletionInProgress Indica que el comentario confirmado se está retirando.
 * @param commentDeleteError Mensaje que se muestra cuando no se pudo eliminar el comentario.
 */
data class ReviewState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val share: ReviewShareState = ReviewShareState(),
    val loading: Boolean = false,
    val error: Int? = null,
    val isBookmarked: Boolean = false, // <- NUEVO CAMPO
    val product: ProductContent? = null,
    val review: ReviewContent? = null,
    val isLocal: Boolean = false,
    val canManage: Boolean = false,
    val canModerate: Boolean = false,
    @param:StringRes val moderationError: Int? = null,
    val actionsMenuExpanded: Boolean = false,
    val deletionRequested: Boolean = false,
    val replies: List<ReplyContent> = emptyList(),
    val replyText: String = "",
    val expandedReplies: Map<Int, Boolean> = emptyMap(),
    val superlikeDialogVisible: Boolean = false,
    val superlikePackages: List<SuperlikePackage> = emptyList(),
    val superlikeBalance: Int = 0,
    val superlikeBalanceLoaded: Boolean = false,
    val superlikeCount: Int = 0,
    val alreadySuperliked: Boolean = false,
    val superlikeInProgress: Boolean = false,
    val superlikeError: Boolean = false,
    val superlikePaymentStatus: String? = null,
    val checkoutUrl: String? = null,
    val likeInProgress: Boolean = false,
    val pendingCommentLikeIds: Set<Int> = emptySet(),
    val commentLikeError: Int? = null,
    val replyInProgress: Boolean = false,
    val replyError: Int? = null,
    val replyTarget: ReplyTarget? = null,
    val isDisliked: Boolean = false,
    val dislikes: Int = 0,
    val dislikeInProgress: Boolean = false,
    val reliability: ReviewReliabilityInfo? = null,
    // Recarga pedida al deslizar y su posible fallo; la reseña sigue visible en ambos casos.
    val refreshing: Boolean = false,
    @param:StringRes val refreshError: Int? = null,
    val commentPendingDeletion: Int? = null,
    val commentDeletionInProgress: Boolean = false,
    @param:StringRes val commentDeleteError: Int? = null
)
