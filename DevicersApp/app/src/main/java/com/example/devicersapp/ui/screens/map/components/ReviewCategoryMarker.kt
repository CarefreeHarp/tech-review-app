package com.example.devicersapp.ui.screens.map.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Marcador de categoría con punta para ubicaciones originales y círculo para el despliegue spiderfy.
 *
 * @param showPointer Muestra la punta inferior; se desactiva para las posiciones desplazadas.
 */
@Composable
fun ReviewCategoryMarker(
    categoryId: Int?,
    categoryName: String?,
    onClick: () -> Unit,
    showPointer: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val markerShape = if (showPointer) MapMarkerShape else CircleShape
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(animationSpec = tween(durationMillis = 350)) +
                fadeIn(animationSpec = tween(durationMillis = 350)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(if (showPointer) 54.dp else 42.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = markerShape
                )
                .clip(markerShape)
                .background(colors.surface)
                .border(
                    width = 2.dp,
                    color = colors.primary,
                    shape = markerShape
                )
                .clickable { onClick() },
            contentAlignment = Alignment.TopCenter
        ) {
            Icon(
                imageVector = resolveCategoryIcon(
                    categoryId = categoryId,
                    categoryName = categoryName
                ),
                contentDescription = categoryName ?: stringResource(R.string.map_filter_category),
                tint = colors.primary,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(22.dp)
            )
        }
    }
}

/**
 * Resuelve el ícono de Compose según el identificador o nombre de categoría.
 */
private fun resolveCategoryIcon(
    categoryId: Int?,
    categoryName: String?
): ImageVector {
    val name = categoryName?.lowercase() ?: ""
    // Los IDs conocidos tienen prioridad incluso si el nombre de categoría es contradictorio.
    return when (categoryId) {
        1 -> Icons.Default.Speaker
        2 -> Icons.Default.PhoneAndroid
        3 -> Icons.Default.Headphones
        4 -> Icons.Default.Laptop
        5 -> Icons.Default.VideogameAsset
        else -> when {
            name.contains("celular") || name.contains("teléfono") || name.contains("phone") || name.contains("móvil") -> Icons.Default.PhoneAndroid
            name.contains("auricular") || name.contains("audífono") || name.contains("headphone") -> Icons.Default.Headphones
            name.contains("audio") || name.contains("parlante") || name.contains("altavoz") -> Icons.Default.Speaker
            name.contains("computador") || name.contains("laptop") || name.contains("portátil") || name.contains("pc") -> Icons.Default.Laptop
            name.contains("videojuego") || name.contains("consola") || name.contains("juego") || name.contains("gaming") -> Icons.Default.VideogameAsset
            else -> Icons.Default.Devices
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReviewCategoryMarkerPreview() {
    DevicersAppTheme {
        ReviewCategoryMarker(
            categoryId = 2,
            categoryName = null,
            onClick = {}
        )
    }
}
