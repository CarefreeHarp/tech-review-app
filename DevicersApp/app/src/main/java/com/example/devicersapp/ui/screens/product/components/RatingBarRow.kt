package com.example.devicersapp.ui.screens.product.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.RatingDistribution
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Muestra una fila de distribución de calificaciones con su progreso y porcentaje.
 *
 * @param distribution Información de calificación y progreso que se representa.
 * @param modifier Modificador aplicado a la fila.
 */
@Composable
fun RatingBarRow(
    distribution: RatingDistribution,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = distribution.rating.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier.width(14.dp)
        )
        // La barra ocupa el espacio disponible para adaptarse al ancho de la pantalla.
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .background(
                    colors.border,
                    RoundedCornerShape(4.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(distribution.progress)
                    .height(7.dp)
                    // El dorado de las calificaciones también mide su distribución.
                    .background(
                        colors.rating,
                        RoundedCornerShape(4.dp)
                    )
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(distribution.percentageResId),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
    }
}

/** Muestra una vista previa de una fila de distribución de calificaciones. */
@Composable
@Preview(showBackground = true)
fun RatingBarRowPreview() {
    DevicersAppTheme {
        RatingBarRow(
            distribution = RatingDistribution(
                rating = 5,
                progress = 0.88f,
                percentageResId = R.string.product_rating_five_percentage
            )
        )
    }
}
