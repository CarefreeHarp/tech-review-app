package com.example.devicersapp.ui.screens.map.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                .size(52.dp)
                .clickable { onClick() }
        ) {
            // Burbuja central con el logo de Devicers
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .align(Alignment.Center)
                    .shadow(elevation = 8.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(2.5.dp, colors.primary, CircleShape)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.centermap_icon), // Sustituye por el nombre de tu logo si es diferente
                    contentDescription = "Cluster Devicers",
                    modifier = Modifier.size(28.dp)
                )
            }

            // Placa superior con la cantidad de reseñas agrupadas
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    color = colors.textOnPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}