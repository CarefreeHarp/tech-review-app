package com.example.devicersapp.ui.screens.home.components

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.FeedReviewContent
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.screens.home.HomeState
import com.example.devicersapp.ui.theme.scaledForFeedHeader
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.FeedReviewActionCountText
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.RatingStarsLargeText
import com.example.devicersapp.ui.theme.ReviewContentText
import com.example.devicersapp.ui.utils.images.localImageResIdFor
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import com.example.devicersapp.ui.utils.profile.asUserHandle
import com.example.devicersapp.ui.utils.rating.RatingStars
import com.example.devicersapp.ui.utils.review.ReviewActionsRow
import com.example.devicersapp.ui.utils.animation.bounce
import com.example.devicersapp.ui.utils.animation.bounceClickable
import com.example.devicersapp.ui.utils.animation.rememberBounceState

/**
 * Muestra una reseña del feed editorial: miniatura del producto, autor, calificación y acciones.
 *
 * @param state Estado completo de Home; su categoría de ancho determina la presentación del encabezado.
 */
@Composable
fun FeedReviewItem(
    review: FeedReviewContent,
    state: HomeState,
    onProductClick: () -> Unit = {},
    onViewMoreClick: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onSuperlikeClick: () -> Unit = {},
    onDislikeClick: () -> Unit = {},
    onCommentClick: () -> Unit = {},
    onSendClick: () -> Unit = {},
    onBookmarkClick: () -> Unit = {}, // Recibe la acción de guardar
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    val compactHeader = state.windowSize == AppWindowSize.Compact
    val headerScale = if (state.windowSize == AppWindowSize.Large) 1.5f else 1f
    val imageScale = if (state.windowSize == AppWindowSize.Intermediate) 1.2f else headerScale
    val productImageModifier = Modifier
        // El rebote va antes del recorte para que escale la imagen ya redondeada. Abre otra pantalla,
        // así que la navegación espera a que el rebote se vea.
        .bounceClickable(waitForBounce = true, onClick = onProductClick)
        .size(
            width = 108.dp * imageScale,
            height = 132.dp * imageScale
        )
        .clip(RoundedCornerShape(16.dp * headerScale))
    // El avatar maneja su propio clic; aquí solo se agrega el rebote al tocarlo.
    val avatarBounce = rememberBounceState()
    val viewMoreBounce = rememberBounceState()

    val productImageResId = localImageResIdFor(review.productImage)
    val timeAgo = DateUtils.getRelativeTimeSpanString(
        review.createdAtMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()

    //PRUEBA LOGCAT
    android.util.Log.d(
        "DEVICERS_PREFS",
        "UI reviewId=${review.reviewId}, " +
                "hideLikeCounts=${review.hideLikeCounts}"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = if (compactHeader) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                        // El centro se calcula sobre la imagen y los textos, sin reservar ancho vacío.
                        .width(IntrinsicSize.Max)
                },
                verticalAlignment = Alignment.Top
            ) {
                if (productImageResId != null) {
                    Image(
                        painter = painterResource(productImageResId),
                        contentDescription = stringResource(R.string.review_product_image),
                        modifier = productImageModifier,
                        contentScale = ContentScale.Fit
                    )
                } else {
                    AsyncImage(
                        model = review.productImage,
                        contentDescription = stringResource(R.string.review_product_image),
                        placeholder = painterResource(R.drawable.logo_icono_claro),
                        error = painterResource(R.drawable.logo_icono_claro),
                        modifier = productImageModifier,
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.width(16.dp * headerScale))

                Column(
                    modifier = if (compactHeader) {
                        Modifier.weight(1f)
                    } else {
                        // Limita títulos largos sin forzar ese ancho cuando el contenido es más corto.
                        Modifier.widthIn(max = 296.dp * headerScale)
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (review.authorId != null) ProfileAvatar(
                            onProfileClick = { profileId ->
                                avatarBounce.bounce(afterPress = { onProfileClick(profileId) })
                            },
                            avatarResId = R.drawable.no_pfp_icon,
                            userId = review.authorId,
                            imageUrl = review.authorImage,
                            modifier = Modifier
                                .bounce(avatarBounce)
                                .size(34.dp * headerScale),
                            isVerified = review.authorIsVerified,
                            isBirthday = review.authorIsBirthday
                        )
                        Spacer(modifier = Modifier.width(9.dp * headerScale))
                        Text(
                            text = review.authorUsername?.let {
                                stringResource(R.string.home_feed_author_handle, it.asUserHandle())
                            } ?: stringResource(R.string.anonymous_author),
                            modifier = (if (compactHeader) Modifier.weight(1f) else Modifier)
                                .testTag("feed_review_author")
                                .then(if (review.authorId != null) Modifier.clickable { onProfileClick(review.authorId.toString()) } else Modifier),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleSmall.scaledForFeedHeader(headerScale),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (compactHeader) {
                            Text(
                                text = timeAgo,
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodySmall.scaledForFeedHeader(headerScale)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp * headerScale))

                    Text(
                        text = stringResource(
                            R.string.home_feed_product_metadata,
                            review.productBrand,
                            review.productCategory
                        ),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodySmall.scaledForFeedHeader(headerScale)
                    )

                    Spacer(modifier = Modifier.height(3.dp * headerScale))

                    Text(
                        text = review.productName,
                        modifier = Modifier.bounceClickable(waitForBounce = true, onClick = onProductClick),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium.scaledForFeedHeader(headerScale),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp * headerScale))

                    RatingStars(
                        rating = review.rating,
                        style = RatingStarsLargeText.scaledForFeedHeader(headerScale)
                    )
                }
            }
            if (!compactHeader) {
                Text(
                    text = timeAgo,
                    modifier = Modifier.align(Alignment.TopEnd),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!review.title.isNullOrBlank()) {
            Text(
                text = review.title,
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = review.body,
            color = colors.textSecondary,
            style = ReviewContentText,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        TextButton(
            onClick = { viewMoreBounce.bounce(afterPress = onViewMoreClick) },
            modifier = Modifier
                .align(Alignment.End)
                .bounce(viewMoreBounce)
                .testTag("feed_review_more")
        ) {
            Text(
                text = stringResource(R.string.review_show_more),
                color = colors.primary,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(14.dp))


        ReviewActionsRow(
            likes = review.likes,
            comments = review.comments,
            isLiked = review.isLiked,
            dislikes = state.dislikeStatuses[review.reviewId]?.dislikes,
            isDisliked = state.dislikeStatuses[review.reviewId]?.isDisliked == true,
            onDislikeClick = onDislikeClick,
            isSaved = review.isBookmarked, // <- Pasamos el estado de guardado
            hideLikeCounts = review.hideLikeCounts,
            iconSize = 24.7.dp,
            countTextStyle = FeedReviewActionCountText,
            onLikeClick = onLikeClick,
            onSuperlikeClick = onSuperlikeClick,
            superlikeCount = state.superlikeCounts[review.reviewId] ?: 0,
            isSuperliked = review.reviewId in state.superlikedIds,
            onCommentClick = onCommentClick,
            onSendClick = onSendClick,
            onSaveClick = onBookmarkClick
        )
    }
}

/** Muestra una vista previa de una reseña del feed editorial. */
@Composable
@Preview(showBackground = true)
fun FeedReviewItemPreview() {
    DevicersAppTheme {
        FeedReviewItem(
            state = HomeState(),
            review = com.example.devicersapp.ui.models.FeedReviewContent(
                reviewId = 1,
                productId = 1,
                productName = stringResource(R.string.product_title),
                productBrand = stringResource(R.string.product_brand_label),
                productCategory = "",
                productImage = null,
                productAverage = 4.5f,
                authorId = 1,
                authorUsername = stringResource(R.string.username_placeholder),
                authorImage = null,
                rating = 4,
                title = null,
                body = stringResource(R.string.review_reply_text_two),
                likes = 1,
                comments = 4,
                createdAtMillis = 0L,
                isBookmarked = false,
                isLiked = false
            ),
            onBookmarkClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
