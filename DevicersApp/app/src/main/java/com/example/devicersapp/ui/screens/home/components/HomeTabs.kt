package com.example.devicersapp.ui.screens.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchHeadingText
import kotlin.math.PI
import kotlin.math.sin

/** Ancho en reposo de la línea que marca el feed activo. */
private val TabIndicatorWidth = 44.dp

/** Ancho extra que gana la línea a mitad de camino, cuando el estiramiento es máximo. */
private val TabIndicatorStretch = 28.dp

/** Alto de la línea; también reserva su espacio bajo cada pestaña para que el texto no salte. */
private val TabIndicatorHeight = 3.dp

/**
 * Permite alternar entre los feeds y abrir el mapa desde el encabezado de Home.
 *
 * La línea del feed activo se desliza entre Para ti y Siguiendo con un resorte elástico: se estira a
 * mitad de camino, pasa un poco de largo y regresa. El mapa abre otra pantalla, así que la línea no
 * se detiene en él.
 */
@Composable
fun HomeTabs(
    isForYouSelected: Boolean,
    onForYouClick: () -> Unit,
    onMapClick: () -> Unit,
    onFollowingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val items = listOf(
        Triple(
            R.string.home_tab_for_you,
            R.drawable.for_you_icon,
            onForYouClick
        ),
        Triple(
            R.string.map_title,
            R.drawable.map_icon,
            onMapClick
        ),
        Triple(
            R.string.home_tab_following,
            R.drawable.following_icon,
            onFollowingClick
        )
    )
    // Posición de la línea en índices de pestaña: 0 es Para ti y 2 es Siguiendo.
    val indicatorPosition by animateFloatAsState(
        targetValue = if (isForYouSelected) 0f else 2f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "homeTabIndicator"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val tabWidth = maxWidth / items.size
        // Avance del viaje entre las dos pestañas (0 a 1); el seno estira la línea a mitad de camino.
        val travel = indicatorPosition / 2f
        val indicatorWidth = (TabIndicatorWidth + TabIndicatorStretch * sin(PI * travel).toFloat())
            .coerceAtLeast(TabIndicatorWidth * 0.8f)
        // La línea se centra bajo la pestaña que ocupa su posición actual.
        val indicatorCenter = tabWidth * (indicatorPosition + 0.5f)

        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index,
                item ->
                val selected = (index == 0 && isForYouSelected) || (index == 2 && !isForYouSelected)
                val textColor by animateColorAsState(
                    targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                    label = "homeTabText$index"
                )
                val iconColor by animateColorAsState(
                    targetValue = if (selected) colors.primary else colors.textSecondary,
                    label = "homeTabIcon$index"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag(if (index == 0) "home_tab_for_you" else if (index == 2) "home_tab_following" else "home_tab_map")
                        .then(
                            // Los feeds son pestañas y comunican cuál está activa a TalkBack y a las pruebas;
                            // el mapa abre otra pantalla, así que se anuncia como botón y no como pestaña.
                            if (index == 1) {
                                Modifier.clickable(
                                    role = Role.Button,
                                    onClick = item.third
                                )
                            } else {
                                Modifier.selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = item.third
                                )
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(item.first),
                        color = textColor,
                        style = SearchHeadingText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Icon(
                        painter = painterResource(item.second),
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Reserva el alto de la línea en todas las pestañas: la línea viaja por encima.
                    Spacer(modifier = Modifier.height(TabIndicatorHeight))
                }
            }
        }

        Spacer(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = indicatorCenter - indicatorWidth / 2)
                .width(indicatorWidth)
                .height(TabIndicatorHeight)
                .background(colors.primary, RoundedCornerShape(TabIndicatorHeight))
        )
    }
}

/** Presenta las tres opciones de navegación del encabezado principal. */
@Preview(showBackground = true)
@Composable
fun HomeTabsPreview() {
    DevicersAppTheme {
        HomeTabs(
            isForYouSelected = true,
            onForYouClick = {},
            onMapClick = {},
            onFollowingClick = {}
        )
    }
}
