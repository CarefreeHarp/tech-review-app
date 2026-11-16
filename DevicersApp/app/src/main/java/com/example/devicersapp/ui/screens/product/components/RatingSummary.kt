package com.example.devicersapp.ui.screens.product.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.ui.theme.DevicersAppTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.rating.RatingStars
import kotlin.math.roundToInt

/**
 * Muestra el promedio y la distribución de las reseñas recibidas desde el backend.
 */
@Composable
fun RatingSummary(
    averageRating: Double,
    reviewCount: Int,
    distribution: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    val roundedRating =
        if (reviewCount > 0) {
            averageRating.roundToInt().coerceIn(1, 5)
        } else {
            0
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Column {

            Text(
                text = String.format(
                    "%.1f",
                    averageRating
                ),
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            if (roundedRating > 0) {
                RatingStars(
                    rating = roundedRating
                )
            }

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            Text(
                text = stringResource(
                    R.string.remote_review_count,
                    reviewCount
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Spacer(
            modifier = Modifier.width(24.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            for (rating in 5 downTo 1) {

                val amount = distribution[rating] ?: 0

                val progress =
                    if (reviewCount > 0) {
                        amount.toFloat() / reviewCount.toFloat()
                    } else {
                        0f
                    }

                RatingDistributionRow(
                    rating = rating,
                    progress = progress
                )
            }
        }
    }
}

/** Muestra el resumen de calificaciones de un producto que aún no tiene reseñas. */
@Preview(showBackground = true)
@Composable
private fun RatingSummaryPreview() {
    DevicersAppTheme {
        RatingSummary(
            averageRating = 0.0,
            reviewCount = 0,
            distribution = emptyMap()
        )
    }
}
