package com.example.devicersapp.ui.screens.home.components

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

/**
 * Muestra una reseña del feed editorial: miniatura del producto, autor, calificación y acciones.
 */
@Composable
fun FeedReviewItem(
    review: FeedReviewContent,
    onProductClick: () -> Unit = {},
    onViewMoreClick: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onCommentClick: () -> Unit = {},
    onSendClick: () -> Unit = {},
    onBookmarkClick: () -> Unit = {}, // Recibe la acción de guardar
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    val productImageModifier = Modifier
        .size(
            width = 108.dp,
            height = 132.dp
        )
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onProductClick)

    val productImageResId = localImageResIdFor(review.productImage)
    val timeAgo = DateUtils.getRelativeTimeSpanString(
        review.createdAtMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(
                        onProfileClick = onProfileClick,
                        avatarResId = R.drawable.no_pfp_icon,
                        userId = review.authorId,
                        imageUrl = review.authorImage,
                        modifier = Modifier.size(34.dp),
                        isVerified = review.authorIsVerified
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = stringResource(
                            R.string.home_feed_author_handle,
                            (review.authorUsername).asUserHandle()
                        ),
                        modifier = Modifier.weight(1f).testTag("feed_review_author")
                            .clickable { onProfileClick(review.authorId.toString()) },
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeAgo,
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(
                        R.string.home_feed_product_metadata,
                        review.productBrand,
                        review.productCategory
                    ),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = review.productName,
                    modifier = Modifier.clickable(onClick = onProductClick),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingStars(
                        rating = review.rating,
                        style = RatingStarsLargeText
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.home_feed_review_rating,
                            review.rating
                        ),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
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
            onClick = onViewMoreClick,
            modifier = Modifier.align(Alignment.End).testTag("feed_review_more")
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
            isSaved = review.isBookmarked, // <- Pasamos el estado de guardado
            iconSize = 24.7.dp,
            countTextStyle = FeedReviewActionCountText,
            onLikeClick = onLikeClick,
            onCommentClick = onCommentClick,
            onSendClick = onSendClick,
            onSaveClick = onBookmarkClick // <- Conectamos el evento
        )
    }
}

/** Muestra una vista previa de una reseña del feed editorial. */
@Composable
@Preview(showBackground = true)
fun FeedReviewItemPreview() {
    DevicersAppTheme {
        FeedReviewItem(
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