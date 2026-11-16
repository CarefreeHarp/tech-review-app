package com.example.devicersapp.ui.screens.assistant.components

import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.models.UserInfo
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.profile.asUserHandle

/**
 * Acceso a la reseña mejor valorada de un producto recomendado, con su autor y su calificación.
 *
 * @param review Reseña destacada que eligió el ViewModel.
 * @param onClick Recibe el ID de la reseña para abrirla.
 */
@Composable
fun AssistantFeaturedReview(
    review: ReviewInfo,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AssistChip(
        onClick = { onClick(review.id) },
        modifier = modifier.testTag("assistant_featured_review_${review.id}"),
        label = {
            Text(
                text = stringResource(
                    R.string.assistant_featured_review,
                    review.user?.username?.asUserHandle().orEmpty(),
                    review.rating
                ),
                style = MaterialTheme.typography.bodySmall
            )
        },
        colors = AssistChipDefaults.assistChipColors(labelColor = LocalDevicersColors.current.primaryText)
    )
}

/** Vista previa de una reseña destacada de cinco estrellas. */
@Composable
@Preview(showBackground = true)
fun AssistantFeaturedReviewPreview() {
    DevicersAppTheme {
        AssistantFeaturedReview(
            review = ReviewInfo(
                id = 1,
                userId = 10,
                articleId = 1,
                rating = 5,
                title = "Excelente",
                body = "Muy buena cámara.",
                isActive = true,
                createdAt = "2025-01-01T10:00:00Z",
                updatedAt = "2025-01-01T10:00:00Z",
                user = UserInfo(
                    id = 10,
                    email = "maria@test.com",
                    username = "maria",
                    firebaseUid = null,
                    biography = null,
                    profileImageUrl = null,
                    notificationsLastViewedAt = null,
                    isActive = true,
                    createdAt = "2025-01-01T10:00:00Z",
                    updatedAt = "2025-01-01T10:00:00Z"
                )
            ),
            onClick = {}
        )
    }
}
