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
import com.example.devicersapp.ui.screens.product.ReviewSummaryState
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Cantidad mínima de reseñas para que un resumen tenga sentido. */
const val MIN_REVIEWS_FOR_SUMMARY = 3

/**
 * Tarjeta con el resumen de reseñas generado con IA. No se muestra si falta la clave de Gemini o si
 * el producto tiene menos de [MIN_REVIEWS_FOR_SUMMARY] reseñas.
 */
@Composable
fun ReviewSummaryCard(
    state: ReviewSummaryState,
    reviewCount: Int,
    onSummarizeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isAvailable || reviewCount < MIN_REVIEWS_FOR_SUMMARY) return
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_ai_summary")
            .background(color = colors.surfaceSecondary, shape = RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.product_ai_summary_title),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(8.dp))

        val summary = state.summary
        when {
            state.isLoading -> CircularProgressIndicator(
                modifier = Modifier.size(24.dp).testTag("product_ai_summary_loading"),
                color = colors.primary,
                strokeWidth = 2.dp
            )
            summary != null -> SummaryContent(summary)
            else -> {
                if (state.failed) {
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
                            if (state.failed) R.string.product_ai_summary_retry else R.string.product_ai_summary_action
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

/** Muestra el resumen y, si existen, los puntos a favor y en contra. */
@Composable
private fun SummaryContent(summary: ReviewSummary) {
    val colors = LocalDevicersColors.current
    Text(
        text = summary.summary,
        modifier = Modifier.testTag("product_ai_summary_text"),
        color = colors.textPrimary,
        style = MaterialTheme.typography.bodyMedium
    )
    if (summary.pros.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.product_ai_summary_pros), color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
        summary.pros.forEach { Text("• $it", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall) }
    }
    if (summary.cons.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.product_ai_summary_cons), color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
        summary.cons.forEach { Text("• $it", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall) }
    }
}

/** Vista previa con un resumen ya generado. */
@Composable
@Preview(showBackground = true)
fun ReviewSummaryCardPreview() {
    DevicersAppTheme {
        ReviewSummaryCard(
            state = ReviewSummaryState(
                isAvailable = true,
                summary = ReviewSummary(
                    summary = "Los usuarios destacan la batería y la cámara; algunos mencionan que se calienta.",
                    pros = listOf("Batería duradera", "Buena cámara"),
                    cons = listOf("Se calienta con juegos")
                )
            ),
            reviewCount = 5,
            onSummarizeClick = {}
        )
    }
}
