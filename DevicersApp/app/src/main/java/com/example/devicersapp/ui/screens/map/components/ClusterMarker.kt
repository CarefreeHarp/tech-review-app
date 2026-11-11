package com.example.devicersapp.ui.screens.map.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.ui.theme.DevicersAppTheme
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Representa un grupo de reseñas en el mapa con el logo de Devicers y un contador numérico.
 *
 * @param count Cantidad total de reseñas agrupadas dentro del clúster.
 * @param onClick Acción ejecutada al tocar el marcador (activa el despliegue en espiral).
 * @param modifier Ajustes de diseño proporcionados por el contenedor.
 */
@Composable
fun ClusterMarker(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    var visible by remember { mutableStateOf(false) }

    // Activa la animación de entrada al montarse el componente
    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(animationSpec = tween(durationMillis = 400)) +
                fadeIn(animationSpec = tween(durationMillis = 400)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(64.dp)
                .clickable { onClick() }
        ) {
            // Burbuja central con el logo de Devicers
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(60.dp)
                    .align(Alignment.BottomCenter)
                    .shadow(
                        elevation = 8.dp,
                        shape = MapMarkerShape
                    )
                    .clip(MapMarkerShape)
                    .background(colors.surface)
                    .border(
                        width = 2.5.dp,
                        color = colors.primary,
                        shape = MapMarkerShape
                    )
                    .padding(top = 9.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Icon(
                    painter = painterResource(R.drawable.logo_icono_claro),
                    contentDescription = stringResource(R.string.map_cluster_marker),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Placa superior con la cantidad de reseñas agrupadas
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(
                        x = 2.dp,
                        y = (-2).dp
                    )
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (count > 99) stringResource(R.string.map_cluster_count_overflow) else count.toString(),
                    color = colors.textOnPrimary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ClusterMarkerPreview() {
    DevicersAppTheme {
        ClusterMarker(
            count = 25,
            onClick = {}
        )
    }
}
