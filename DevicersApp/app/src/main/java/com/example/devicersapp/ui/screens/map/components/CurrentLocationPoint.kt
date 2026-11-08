
package com.example.devicersapp.ui.screens.map.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Representa la ubicación del usuario mediante un círculo central
 * con borde delgado y un anillo que se expande suavemente.
 *
 * @param modifier Ajustes de presentación para el indicador.
 */
@Composable
fun CurrentLocationPoint(modifier: Modifier = Modifier) {
    val colors = LocalDevicersColors.current

    val transition = rememberInfiniteTransition(
        label = "locationPulse"
    )

    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Restart
        ),
        label = "locationPulseProgress"
    )

    // Tamaño del círculo central y grosor de su borde.
    val pointRadius = 10.dp
    val borderWidth = 2.dp

    Canvas(modifier = modifier.size(24.dp)) {

        // Anillo animado que se expande y desaparece.
        drawCircle(
            color = colors.primary.copy(
                alpha = (1f - progress) * 0.85f
            ),
            radius = (9.dp + 12.dp * progress).toPx(),
            style = Stroke(width = 22.dp.toPx())
        )

        // Círculo central.
        drawCircle(
            color = colors.primary,
            radius = pointRadius.toPx()
        )

        // Borde delgado alrededor del círculo.
        drawCircle(
            color = colors.textOnPrimary,
            radius = pointRadius.toPx(),
            style = Stroke(width = borderWidth.toPx())
        )
    }
}

/** Muestra el indicador de ubicación con el tema de la aplicación. */
@Preview(showBackground = true)
@Composable
fun CurrentLocationPointPreview() {
    DevicersAppTheme {
        CurrentLocationPoint()
    }
}
