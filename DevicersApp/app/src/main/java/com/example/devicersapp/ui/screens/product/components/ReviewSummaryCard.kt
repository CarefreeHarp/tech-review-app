package com.example.devicersapp.ui.screens.product.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.data.ai.ReviewSummary
import com.example.devicersapp.ui.screens.product.ProductState
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Tarjeta con el resumen de reseñas generado con IA. Indica si falta la clave de Gemini o si el
 * producto aún no tiene reseñas, en lugar de ofrecer el botón en esos casos.
 */
@Composable
fun ReviewSummaryCard(
    state: ProductState,
    onSummarizeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_ai_summary")
            .background(
                color = colors.surfaceSecondary,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.product_ai_summary_title),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(8.dp))

        val summary = state.reviewSummary
        when {
            !state.isSummaryAvailable -> Text(
                text = stringResource(R.string.product_ai_summary_missing_api_key),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            state.isSummaryLoading -> CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .testTag("product_ai_summary_loading"),
                color = colors.primary,
                strokeWidth = 2.dp
            )
            summary != null -> ReviewSummaryContent(summary = summary)
            state.reviews.isEmpty() -> Text(
                text = stringResource(R.string.product_ai_summary_empty),
                modifier = Modifier.testTag("product_ai_summary_empty"),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            else -> {
                if (state.summaryFailed) {
                    Text(
                        text = stringResource(R.string.product_ai_summary_error),
                        modifier = Modifier.testTag("product_ai_summary_error"),
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = onSummarizeClick,
                    modifier = Modifier.testTag("product_ai_summary_button")
                ) {
                    Text(
                        text = stringResource(
                            if (state.summaryFailed) {
                                R.string.product_ai_summary_retry
                            } else {
                                R.string.product_ai_summary_action
                            }
                        ),
                        color = colors.primaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.product_ai_summary_disclaimer),
            color = colors.textSecondary,
            style = CardMetadataText
        )
    }
}

/** Vista previa con un resumen ya generado. */
@Composable
@Preview(showBackground = true)
fun ReviewSummaryCardPreview() {
    DevicersAppTheme {
        ReviewSummaryCard(
            state = ProductState(
                isSummaryAvailable = true,
                reviewSummary = ReviewSummary(
                    summary = "Los usuarios destacan la batería y la cámara; algunos mencionan que se calienta.",
                    pros = listOf(
                        "Batería duradera",
                        "Buena cámara"
                    ),
                    cons = listOf("Se calienta con juegos")
                )
            ),
            onSummarizeClick = {}
        )
    }
}
