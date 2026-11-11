package com.example.devicersapp.ui.utils.adaptive

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Agrupa los anchos de ventana usados por las tres presentaciones adaptativas de la aplicación. */
enum class AppWindowSize {
    Compact,
    Intermediate,
    Large;

    companion object {
        /** Clasifica la ventana actual; agrupa los anchos oficiales mediano y expandido. */
        fun fromWidth(width: Dp): AppWindowSize = when {
            width < 600.dp -> Compact
            width < 1200.dp -> Intermediate
            else -> Large
        }
    }
}
