package com.example.devicersapp.ui.screens.map.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/** Silueta circular con una punta inferior que señala la coordenada del marcador. */
internal object MapMarkerShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            moveTo(
                x = size.width / 2f,
                y = size.height
            )
            // El arco deja una abertura inferior para unir la burbuja con la punta sin líneas internas.
            arcTo(
                rect = Rect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.width
                ),
                startAngleDegrees = 70f,
                sweepAngleDegrees = -320f,
                forceMoveTo = false
            )
            close()
        }
        return Outline.Generic(path)
    }
}
