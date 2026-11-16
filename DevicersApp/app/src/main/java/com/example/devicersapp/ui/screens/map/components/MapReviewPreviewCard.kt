package com.example.devicersapp.ui.screens.map.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.MapReviewPreview
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.models.ReviewLocation
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.ReviewContentText
import com.example.devicersapp.ui.utils.rating.RatingStars
import java.time.Duration
import java.time.Instant

/**
 * Panel pequeño con la información mínima de la reseña tocada en el mapa.
 * Al tocarlo se abre el detalle completo de la reseña.
 *
 * @param preview Reseña seleccionada con el producto y el autor ya consultados, o en consulta.
 * @param onOpenReview Solicita abrir el detalle de la reseña.
 * @param onDismiss Solicita cerrar el panel.
 * @param modifier Modificador aplicado al panel.
 */
@Composable
fun MapReviewPreviewCard(
    preview: MapReviewPreview,
    onOpenReview: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val review = preview.mapReview.review
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_review_preview")
            .shadow(elevation = 8.dp, shape = shape)
            .background(color = colors.surface, shape = shape)
            .clickable { onOpenReview(review.id) }
            .padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Mientras se consulta el producto se muestra la categoría, que ya viene con la reseña.
            Text(
                text = preview.productName?.takeIf { it.isNotBlank() }
                    ?: review.article?.categoryName.orEmpty(),
                modifier = Modifier.weight(1f),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("map_review_preview_close")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.map_review_preview_close),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(end = 12.dp)) {
            if (review.rating in 0..5) RatingStars(rating = review.rating)
            review.title?.takeIf { it.isNotBlank() }?.let { title ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = colors.textPrimary,
                    style = ReviewContentText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = review.body,
                color = colors.textSecondary,
                style = ReviewContentText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = listOfNotNull(
                        if (review.userId == null) stringResource(R.string.anonymous_author)
                        else preview.authorName?.let { stringResource(R.string.map_review_preview_by, it) },
                        reviewAge(review.createdAt)
                    ).joinToString(" · "),
                    modifier = Modifier.weight(1f),
                    color = colors.textSecondary,
                    style = CardMetadataText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.map_review_preview_open),
                    color = colors.primaryText,
                    style = CardMetadataText,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Antigüedad corta de la reseña; en el mapa nunca supera las 24 horas. */
@Composable
private fun reviewAge(createdAt: String): String? {
    val created = runCatching { Instant.parse(createdAt) }.getOrNull() ?: return null
    val minutes = Duration.between(created, Instant.now()).toMinutes().coerceAtLeast(0)
    return if (minutes < 60) {
        stringResource(R.string.map_review_preview_minutes, minutes.toInt())
    } else {
        stringResource(R.string.map_review_preview_hours, (minutes / 60).toInt())
    }
}

/** Vista previa del panel con el producto y el autor ya consultados. */
@Preview(showBackground = true)
@Composable
fun MapReviewPreviewCardPreview() {
    DevicersAppTheme {
        MapReviewPreviewCard(
            preview = MapReviewPreview(
                mapReview = MapReview(
                    review = ReviewInfo(
                        id = 1, userId = 1, articleId = 1, rating = 4,
                        title = "Muy buena batería",
                        body = "Me dura todo el día y carga rápido, aunque se calienta un poco con juegos.",
                        isActive = true,
                        createdAt = Instant.now().minusSeconds(2 * 60 * 60).toString(),
                        updatedAt = Instant.now().toString()
                    ),
                    location = ReviewLocation(4.6097, -74.0817)
                ),
                productName = "Galaxy S25",
                authorName = "juanse",
                loading = false
            ),
            onOpenReview = {},
            onDismiss = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
