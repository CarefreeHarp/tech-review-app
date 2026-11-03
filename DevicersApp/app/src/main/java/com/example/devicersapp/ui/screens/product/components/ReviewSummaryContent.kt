package com.example.devicersapp.ui.screens.product.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.data.ai.ReviewSummary
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Presenta el texto generado y los puntos a favor y en contra disponibles. */
@Composable
fun ReviewSummaryContent(
    summary: ReviewSummary,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    androidx.compose.foundation.layout.Column(modifier = modifier) {
        Text(
            text = summary.summary,
            modifier = Modifier.testTag("product_ai_summary_text"),
            color = colors.textPrimary,
            style = MaterialTheme.typography.bodyMedium
        )
        if (summary.pros.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.product_ai_summary_pros),
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelLarge
            )
            summary.pros.forEach { point ->
                Text(
                    text = "• $point",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (summary.cons.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.product_ai_summary_cons),
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelLarge
            )
            summary.cons.forEach { point ->
                Text(
                    text = "• $point",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Muestra un ejemplo de contenido generado para la tarjeta. */
@Preview(showBackground = true)
@Composable
private fun ReviewSummaryContentPreview() {
    DevicersAppTheme {
        ReviewSummaryContent(
            summary = ReviewSummary(
                summary = "Los usuarios destacan la batería.",
                pros = listOf("Batería duradera"),
                cons = listOf("Se calienta")
            )
        )
    }
}
