package com.example.devicersapp.ui.screens.review

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import android.content.ActivityNotFoundException
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalUriHandler
import com.example.devicersapp.ui.utils.superlike.SuperlikeDialog
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.TextButton
import com.example.devicersapp.ui.models.ProductContent
import com.example.devicersapp.ui.models.ReviewContent
import com.example.devicersapp.ui.utils.chat.ReviewShareSheet

import com.example.devicersapp.ui.utils.profile.asUserHandle
import com.example.devicersapp.ui.screens.review.components.ReviewSkeleton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import androidx.compose.ui.res.stringResource
import com.example.devicersapp.ui.screens.review.components.DeleteCommentDialog
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh
import com.example.devicersapp.ui.screens.review.components.ReplyComposer
import com.example.devicersapp.ui.screens.review.components.ReplyList
import com.example.devicersapp.ui.screens.review.components.ReplyTargetBanner
import com.example.devicersapp.ui.screens.review.components.ReviewActionsMenu
import com.example.devicersapp.ui.screens.review.components.ReviewDetail
import com.example.devicersapp.ui.screens.review.components.ReviewProductSummary
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle

/**
 * Configura el detalle de una reseña y observa su estado desde el ViewModel.
 *
 * @param onDeleteRequested Acción solicitada cuando el autor elimina su reseña; se resuelve desde su perfil.
 * @param onReviewRemoved Acción solicitada cuando un administrador eliminó una reseña ajena, para salir del detalle.
 */
@Composable
fun ReviewView(
    reviewId: Int,
    localReview: Boolean = false,
    onEditClick: (Int) -> Unit = {},
    onDeleteRequested: (Int) -> Unit = {},
    onReviewRemoved: () -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onProductClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ReviewViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    val uriHandler = LocalUriHandler.current
    LaunchedEffect(uiState.checkoutUrl) {
        uiState.checkoutUrl?.let { url ->
            try {
                uriHandler.openUri(url)
                viewModel.clearCheckoutUrl()
            } catch (error: IllegalArgumentException) {
                viewModel.onCheckoutOpenFailed()
            } catch (error: ActivityNotFoundException) {
                viewModel.onCheckoutOpenFailed()
            }
        }
    }
    if (uiState.superlikeDialogVisible) {
        SuperlikeDialog(
            balance = uiState.superlikeBalance,
            purchaseOnly = false,
            reviewCount = uiState.superlikeCount,
            packages = uiState.superlikePackages,
            alreadyGiven = uiState.alreadySuperliked,
            paymentStatus = uiState.superlikePaymentStatus,
            inProgress = uiState.superlikeInProgress || (!uiState.superlikeBalanceLoaded && !uiState.superlikeError),
            error = uiState.superlikeError,
            onGive = viewModel::giveSuperlike,
            onPurchase = viewModel::purchaseSuperlikes,
            onDismiss = viewModel::closeSuperlikes
        )
    }

    LaunchedEffect(reviewId, localReview) {
        if (localReview) viewModel.loadLocalReview(reviewId) else viewModel.loadReview(reviewId)
    }

    ReviewViewContent(
        state = uiState,
        onRefresh = viewModel::onRefresh,
        onShareDismiss = viewModel::closeReviewShare,
        onShareToChat = viewModel::shareReviewTo,
        onRetry = { viewModel.loadReview(reviewId) },
        onEditClick = { id ->
            if (uiState.canManage && !uiState.deletionRequested) {
                viewModel.setActionsMenuExpanded(false)
                onEditClick(id)
            }
        },
        onDeleteClick = { viewModel.requestDeletion()?.let(onDeleteRequested) },
        onModerateDeleteClick = { viewModel.deleteAsAdmin(onReviewRemoved) },
        onActionsMenuChange = viewModel::setActionsMenuExpanded,
        onShareReview = { viewModel.openReviewShare(reviewId) },
        onLikeClick = viewModel::onLikeClick,
        onSuperlikeClick = viewModel::openSuperlikes,
        onDislikeClick = viewModel::onDislikeClick,
        onSaveClick = viewModel::onBookmarkClick, // <- 3. AQUÍ SE CONECTA AL VIEWMODEL
        onCommentLikeClick = viewModel::onCommentLikeClick,
        onAuthorClick = onAuthorClick,
        onReplyTextChange = viewModel::onReplyTextChange,
        onProductClick = onProductClick,
        onSendReply = viewModel::onSendReply,
        onViewAnswers = viewModel::onViewAnswers,
        onReplyClick = viewModel::onReplyToComment,
        onCancelReply = viewModel::onCancelReply,
        onDeleteCommentClick = viewModel::onDeleteCommentClick,
        onConfirmDeleteComment = viewModel::onConfirmDeleteComment,
        onDismissDeleteComment = viewModel::onDismissDeleteComment,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla el producto, la reseña, las respuestas y el compositor.
 *
 * @param onLikeClick Acción solicitada al dar o quitar el like de la reseña.
 * @param onDislikeClick Acción solicitada al dar o quitar el dislike de la reseña.
 * @param onReplyClick Acción solicitada al elegir "Responder" en un comentario; recibe su ID.
 * @param onCancelReply Acción solicitada para dejar de responder al comentario elegido.
 * @param onModerateDeleteClick Acción solicitada cuando un administrador elimina una reseña ajena.
 * @param onDeleteCommentClick Acción solicitada al tocar "Eliminar" en un comentario propio; recibe su ID.
 * @param onConfirmDeleteComment Acción solicitada al confirmar la eliminación en el diálogo.
 * @param onDismissDeleteComment Acción solicitada al cancelar la eliminación.
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre la reseña para recargarla.
 */
@Composable
fun ReviewViewContent(
    state: ReviewState,
    onRefresh: () -> Unit = {},
    onShareDismiss: () -> Unit = {},
    onShareToChat: (String) -> Unit = {},
    onEditClick: (Int) -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onModerateDeleteClick: () -> Unit = {},
    onActionsMenuChange: (Boolean) -> Unit = {},
    onShareReview: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onSuperlikeClick: () -> Unit = {},
    onDislikeClick: () -> Unit = {},
    onCommentLikeClick: (Int) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onReplyTextChange: (String) -> Unit,
    onProductClick: (Int) -> Unit,
    onSendReply: () -> Unit,
    onSaveClick: () -> Unit = {}, //NUEVO
    onViewAnswers: (Int) -> Unit = {},
    onReplyClick: (Int) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onDeleteCommentClick: (Int) -> Unit = {},
    onConfirmDeleteComment: () -> Unit = {},
    onDismissDeleteComment: () -> Unit = {},
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {}
) {
    ReviewShareSheet(
        state.share,
        onShareDismiss,
        onShareToChat
    )
    if (state.commentPendingDeletion != null) {
        DeleteCommentDialog(
            onConfirm = onConfirmDeleteComment,
            onDismiss = onDismissDeleteComment,
            inProgress = state.commentDeletionInProgress
        )
    }
    // Referencia al campo de texto, no estado de pantalla: permite enfocarlo al elegir "Responder".
    val replyFocusRequester = remember { FocusRequester() }

    // Centra el contenido dentro de los márgenes definidos por el estado de pantalla.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        state.error?.let { error ->
            Column(contentModifier) {
                Text(stringResource(error))
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.home_feed_retry))
                }
            }
            return@Box
        }
        if (state.loading) {
            ReviewSkeleton(
                modifier = contentModifier,
                state = state
            )
            return@Box
        }
        val product = state.product ?: return@Box
        val review = state.review ?: return@Box
        Box(modifier = contentModifier.testTag("review_screen")) {
            // El compositor queda fuera del gesto: solo la reseña y su hilo se deslizan para recargar.
            DevicersPullToRefresh(
                isRefreshing = state.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                ReplyList(
                    onProfileClick = onAuthorClick,
                    replies = state.replies,
                    header = {
                        item {
                            Spacer(modifier = Modifier.height(22.dp))
                            Spacer(modifier = Modifier.height(8.dp))

                            ReviewProductSummary(
                                product = product,
                                onClick = if (state.isLocal) null else ({ onProductClick(product.id ?: product.nameResId) })
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            ReviewDetail(
                                review = review,
                                actions = {
                                    if ((state.canManage || state.canModerate) && !state.isLocal) {
                                        ReviewActionsMenu(
                                            expanded = state.actionsMenuExpanded,
                                            enabled = !state.deletionRequested,
                                            onExpandedChange = onActionsMenuChange,
                                            onEdit = { onEditClick(review.id) },
                                            // El administrador elimina en el sitio; el autor conserva su flujo desde el perfil.
                                            onDelete = if (state.canManage) onDeleteClick else onModerateDeleteClick,
                                            showEdit = state.canManage,
                                            deleteLabelResId = if (state.canManage) {
                                                R.string.review_action_delete
                                            } else {
                                                R.string.review_action_delete_admin
                                            }
                                        )
                                    }
                                },
                                onSendClick = if (state.isLocal) ({}) else onShareReview,
                                onLikeClick = onLikeClick,
                                onSuperlikeClick = if (state.isLocal) null else onSuperlikeClick,
                                superlikeCount = state.superlikeCount,
                                isSuperliked = state.alreadySuperliked,
                                // Las reseñas locales de ejemplo no tienen dislikes ni confiabilidad.
                                dislikes = if (state.isLocal) null else state.dislikes,
                                isDisliked = state.isDisliked,
                                onDislikeClick = onDislikeClick,
                                reliability = state.reliability,
                                isSaved = state.isBookmarked,
                                onSaveClick = onSaveClick, //Nuevo
                                onProfileClick = onAuthorClick
                            )

                            state.commentLikeError?.let { error ->
                                Text(
                                    stringResource(error),
                                    color = LocalDevicersColors.current.textSecondary
                                )
                            }
                            state.moderationError?.let { error ->
                                Text(
                                    stringResource(error),
                                    color = LocalDevicersColors.current.error
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))

                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth(),
                                thickness = 1.dp,
                                color = LocalDevicersColors.current.border
                            )
                        }
                    },
                    onLikeClick = onCommentLikeClick,
                    pendingLikeIds = state.pendingCommentLikeIds,
                    expandedReplies = state.expandedReplies,
                    onViewAnswers = onViewAnswers,
                    onReplyClick = { commentId ->
                        onReplyClick(commentId)
                        // El campo recibe el foco para escribir la respuesta sin un toque adicional.
                        replyFocusRequester.requestFocus()
                    },
                    replyEnabled = !state.replyInProgress,
                    onDeleteClick = onDeleteCommentClick,
                    deleteEnabled = !state.commentDeletionInProgress,
                    modifier = Modifier
                        .testTag("review_comments")
                        .fillMaxSize()
                        .padding(horizontal = if (state.windowSize == AppWindowSize.Large) 0.dp else 20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                // El aviso va junto al compositor para que se vea aunque el hilo esté desplazado.
                (state.replyError ?: state.commentDeleteError ?: state.refreshError)?.let { error ->
                    Text(
                        text = stringResource(error),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalDevicersColors.current.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LocalDevicersColors.current.background)
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
                state.replyTarget?.let { target ->
                    ReplyTargetBanner(
                        authorName = target.authorName,
                        onCancel = onCancelReply,
                        enabled = !state.replyInProgress
                    )
                }
                // Sin un comentario elegido, la respuesta va dirigida al autor de la reseña.
                val replyRecipient = state.replyTarget?.authorName ?: review.authorName.orEmpty()
                ReplyComposer(
                    placeholder = if (state.isLocal) null else stringResource(R.string.remote_review_reply_to, replyRecipient.asUserHandle()),
                    value = state.replyText,
                    onValueChange = onReplyTextChange,
                    onSendClick = onSendReply,
                    enabled = !state.replyInProgress,
                    focusRequester = replyFocusRequester,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Muestra una vista previa del detalle de una reseña en el tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1000
)
fun ReviewViewPreview() {
    val review = ReviewContent(
        authorId = "1",
        productNameResId = R.string.product_title,
        productImageResId = R.drawable.no_pfp_icon,
        productMetadataResId = R.string.product_brand_label,
        rating = 4,
        textResId = R.string.review_reply_text_two,
        likes = 0
    )
    val product = ProductContent(
        R.string.product_title,
        R.string.product_brand_label,
        R.drawable.no_pfp_icon,
        R.string.review_product_image
    )

    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(topBarStyle = TopBarStyle.Review) { innerPadding ->
            ReviewViewContent(
                state = ReviewState(
                    product = product,
                    review = review,
                    replies = review.comments
                ),
                onReplyTextChange = {},
                onProductClick = {},
                onSendReply = {},
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .background(
                        LocalDevicersColors.current.background
                    )
            )
        }
    }
}

/** Muestra una vista previa del detalle de una reseña en el tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1000
)
fun ReviewViewDarkPreview() {
    val review = ReviewContent(
        authorId = "1",
        productNameResId = R.string.product_title,
        productImageResId = R.drawable.no_pfp_icon,
        productMetadataResId = R.string.product_brand_label,
        rating = 4,
        textResId = R.string.review_reply_text_two,
        likes = 0
    )
    val product = ProductContent(
        R.string.product_title,
        R.string.product_brand_label,
        R.drawable.no_pfp_icon,
        R.string.review_product_image
    )

    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(topBarStyle = TopBarStyle.Review) { innerPadding ->
            ReviewViewContent(
                state = ReviewState(
                    product = product,
                    review = review,
                    replies = review.comments
                ),
                onReplyTextChange = {},
                onProductClick = {},
                onSendReply = {},
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .background(
                        LocalDevicersColors.current.background
                    )
            )
        }
    }
}
