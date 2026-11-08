package com.example.devicersapp.ui.screens.map.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Representa un punto de calor suave para las zonas densas de reseñas.
 * Se muestra únicamente durante el zoom out para representar concentración de actividad.
 *
 * @param visible Determina si el nivel de zoom actual corresponde a la vista de calor.
 * @param intensity Multiplicador de tamaño según el número de reseñas en la zona.
 */
@Composable
fun ReviewHeatmapBlob(
    visible: Boolean,
    intensity: Int = 1,
    modifier: Modifier = Modifier
) {
    // A mayor cantidad de reseñas en la zona, mayor diámetro de difusión
    val diameter = (70 + (intensity.coerceAtMost(10) * 12)).dp

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(400)),
        exit = fadeOut(animationSpec = tween(400)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xEEFF3B30), // Núcleo rojo cálido semitransparente
                            Color(0xAAFF9500), // Naranja medio
                            Color(0x55FFCC00), // Amarillo difuminado
                            Color(0x00007AFF)  // Borde exterior transparente
                        )
                    )
                )
        )
    }
}