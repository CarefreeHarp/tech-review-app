package com.example.devicersapp.ui.screens.review.components

import com.example.devicersapp.ui.utils.profile.asUserHandle
import com.example.devicersapp.ui.theme.LocalDevicersColors

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ReviewContent
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.RatingStarsLargeText
import com.example.devicersapp.ui.theme.ReviewContentText
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import com.example.devicersapp.ui.utils.rating.RatingStars
import com.example.devicersapp.ui.utils.review.ReviewActionsRow
import com.example.devicersapp.ui.models.ReviewReliabilityInfo
import com.example.devicersapp.ui.models.labelResId

/**
 * Muestra el cuerpo de una reseña: su autor, su calificación, su texto y sus interacciones.
 *
 * @param review Información visible de la reseña.
 * @param modifier Modificador aplicado al contenedor.
 * @param onProfileClick Acción solicitada al abrir el perfil del autor.
 * @param onLikeClick Acción solicitada al dar o quitar el like de la reseña.
 * @param onSendClick Acción solicitada al compartir la reseña.
 * @param isSaved Indica si la reseña ya está guardada en favoritos.
 * @param onSaveClick Acción solicitada al guardar o quitar de guardados.
 * @param dislikes Cantidad de dislikes; si es nula, no se muestra el botón de dislike.
 * @param isDisliked Indica si el usuario ya dio dislike.
 * @param onDislikeClick Acción solicitada al dar o quitar el dislike.
 * @param reliability Confiabilidad de la reseña; nula si aún no se ha calculado.
 * @param actions Acciones del autor alineadas al extremo derecho de su misma fila.
 */
@Composable
fun ReviewDetail(
    review: ReviewContent,
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {},
    onLikeClick: () -> Unit = {},
    onSuperlikeClick: (() -> Unit)? = null,
    superlikeCount: Int = 0,
    isSuperliked: Boolean = false,
    onSendClick: () -> Unit = {},
    isSaved: Boolean = false, // <- RECIBE EL ESTADO DE GUARDADO
    onSaveClick: () -> Unit = {}, // <- RECIBE EL CLICK
    dislikes: Int? = null,
    isDisliked: Boolean = false,
    onDislikeClick: () -> Unit = {},
    reliability: ReviewReliabilityInfo? = null,
    actions: @Composable () -> Unit = {}
) {
    val colors = LocalDevicersColors.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).then(
                    if (review.authorId.isNotBlank()) Modifier.clickable { onProfileClick(review.authorId) } else Modifier
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (review.authorId.isNotBlank()) ProfileAvatar(
                    onProfileClick = onProfileClick,
                    avatarResId = R.drawable.no_pfp_icon,
                    imageUrl = review.authorImageUrl,
                    userId = review.authorId.toIntOrNull(),
                    profileId = review.authorId,
                    modifier = Modifier.size(48.dp),
                    isVerified = review.authorIsVerified,
                    isBirthday = review.authorIsBirthday
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        modifier = if (review.authorId.isNotBlank()) Modifier.clickable { onProfileClick(review.authorId) } else Modifier,
                        text = review.authorName?.asUserHandle() ?: stringResource(R.string.anonymous_author),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    review.timeAgoResId?.let { timeAgoResId ->
                        Text(
                            text = stringResource(timeAgoResId),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
            actions()
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = if (review.authorId.isNotBlank()) Modifier.clickable { onProfileClick(review.authorId) } else Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RatingStars(
                rating = review.rating,
                style = RatingStarsLargeText
            )
            // El promedio del producto acompaña a la calificación entera que dio el autor.
            review.productAverageResId?.let { averageResId ->
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(averageResId),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
            }
            reliability?.let { info ->
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        R.string.review_reliability,
                        info.score,
                        stringResource(info.level.labelResId())
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        review.title?.takeIf { it.isNotBlank() }?.let { title ->
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = review.body ?: stringResource(review.textResId),
            style = ReviewContentText,
            color = colors.textPrimary
        )

        Spacer(modifier = Modifier.height(18.dp))

        ReviewActionsRow(
            likes = review.likes,
            comments = review.comments.size,
            isLiked = review.isLiked,
            isSaved = isSaved,
            hideLikeCounts = review.hideLikeCounts,
            onLikeClick = onLikeClick,
            onSuperlikeClick = onSuperlikeClick,
            superlikeCount = superlikeCount,
            isSuperliked = isSuperliked,
            onSendClick = onSendClick,
            onSaveClick = onSaveClick, // <- CONECTADO AL ROW
            dislikes = dislikes,
            isDisliked = isDisliked,
            onDislikeClick = onDislikeClick
        )


    }
}

/** Muestra una vista previa del detalle de una reseña. */
@Composable
@Preview(showBackground = true)
fun ReviewDetailPreview() {
    DevicersAppTheme {
        ReviewDetail(
            review = ReviewContent(
                authorId = "1",
                productNameResId = R.string.product_title,
                productImageResId = R.drawable.no_pfp_icon,
                productMetadataResId = R.string.product_brand_label,
                rating = 4,
                textResId = R.string.review_reply_text_two,
                likes = 0
            ),
            isSaved = false,
            onSaveClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}