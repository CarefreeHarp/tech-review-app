package com.example.devicersapp.ui.screens.map.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Marcador circular animado que adapta su ícono según la categoría del producto reseñado.
 */
@Composable
fun ReviewCategoryMarker(
    categoryId: Int?,
    categoryName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(animationSpec = tween(durationMillis = 350)) + fadeIn(animationSpec = tween(durationMillis = 350)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(colors.surface)
                .border(2.dp, colors.primary, CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = resolveCategoryIcon(categoryId, categoryName),
                contentDescription = categoryName ?: "Categoría",
                tint = colors.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Resuelve el ícono de Compose según el identificador o nombre de categoría.
 */
private fun resolveCategoryIcon(categoryId: Int?, categoryName: String?): ImageVector {
    val name = categoryName?.lowercase() ?: ""
    return when {
        // ID 2: Celulares
        categoryId == 2 || name.contains("celular") || name.contains("teléfono") || name.contains("phone") || name.contains("móvil") -> Icons.Default.PhoneAndroid
        // ID 3: Auriculares
        categoryId == 3 || name.contains("auricular") || name.contains("audífono") || name.contains("headphone") -> Icons.Default.Headphones
        // ID 1: Audio general
        categoryId == 1 || name.contains("audio") || name.contains("parlante") || name.contains("altavoz") -> Icons.Default.Speaker
        // ID 4: Computadores
        categoryId == 4 || name.contains("computador") || name.contains("laptop") || name.contains("portátil") || name.contains("pc") -> Icons.Default.Laptop
        // ID 5: Videojuegos
        categoryId == 5 || name.contains("videojuego") || name.contains("consola") || name.contains("juego") || name.contains("gaming") -> Icons.Default.VideogameAsset
        // Fallback genérico si no coincide ninguna
        else -> Icons.Default.Devices
    }
}