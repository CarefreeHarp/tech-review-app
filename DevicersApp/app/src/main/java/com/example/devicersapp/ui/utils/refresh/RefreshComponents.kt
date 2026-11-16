package com.example.devicersapp.ui.utils.refresh

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Permite recargar una pantalla deslizando hacia abajo desde el inicio de su contenido.
 *
 * El gesto solo se detecta si el contenido es desplazable (por ejemplo, una LazyColumn), porque se
 * activa con el desplazamiento que sobra al llegar arriba. El indicador muestra el logo de Devicers.
 *
 * @param isRefreshing Indica que la recarga está en curso; mantiene el indicador visible.
 * @param onRefresh Acción solicitada al soltar el gesto pasado el umbral.
 * @param modifier Modificador aplicado al contenedor del gesto.
 * @param content Contenido desplazable de la pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicersPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    // Estado del gesto (distancia arrastrada), no de pantalla: pertenece al componente visual.
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = pullState,
        indicator = {
            DevicersRefreshIndicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        content = content
    )
}

/**
 * Indicador de recarga con el logo de Devicers. Mientras se desliza, el logo crece y gira según la
 * distancia recorrida, como si el dedo lo enrollara; durante la recarga gira de forma continua.
 *
 * @param state Estado del gesto que informa cuánto se ha deslizado.
 * @param isRefreshing Indica que la recarga está en curso.
 * @param modifier Modificador aplicado al indicador.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicersRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    // El giro continuo solo corre mientras se recarga; deslizando, el giro lo marca el dedo.
    val spin = rememberInfiniteTransition(label = "refreshLogoSpin")
    val spinAngle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "refreshLogoAngle"
    )
    // IndicatorBox ubica, recorta y sombrea el círculo igual que el indicador estándar de Material.
    PullToRefreshDefaults.IndicatorBox(
        state = state,
        isRefreshing = isRefreshing,
        modifier = modifier,
        containerColor = colors.surface
    ) {
        Image(
            painter = painterResource(
                // Cada tema tiene su variante del logo para conservar el contraste con el fondo.
                if (colors.isDarkTheme) R.drawable.logo_icono_oscuro else R.drawable.logo_icono_claro
            ),
            contentDescription = stringResource(R.string.refresh_indicator_description),
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    val pulled = state.distanceFraction.coerceIn(0f, 1f)
                    // Crece de 60 % a su tamaño completo al llegar al umbral de recarga.
                    val scale = if (isRefreshing) 1f else 0.6f + 0.4f * pulled
                    scaleX = scale
                    scaleY = scale
                    rotationZ = if (isRefreshing) spinAngle else 270f * state.distanceFraction
                }
        )
    }
}

/** Muestra el indicador con el logo como se ve durante una recarga. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, heightDp = 120)
@Composable
fun DevicersRefreshIndicatorPreview() {
    DevicersAppTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            DevicersRefreshIndicator(
                state = rememberPullToRefreshState(),
                isRefreshing = true,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/** Muestra el contenedor de recarga con el indicador activo sobre una lista corta. */
@Preview(showBackground = true, heightDp = 240)
@Composable
fun DevicersPullToRefreshPreview() {
    DevicersAppTheme {
        DevicersPullToRefresh(
            isRefreshing = true,
            onRefresh = {},
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                        Text(stringResource(R.string.home_feed_empty))
                    }
                }
            }
        }
    }
}
