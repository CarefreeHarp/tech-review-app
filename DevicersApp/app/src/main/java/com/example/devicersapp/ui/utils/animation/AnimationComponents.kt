package com.example.devicersapp.ui.utils.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Escala a la que se hunde un elemento al tocarlo antes de rebotar a su tamaño. */
private const val BOUNCE_PRESSED_SCALE = 0.84f

/** Duración del hundimiento; lo bastante larga para notarse sin que el toque se sienta lento. */
private const val BOUNCE_PRESS_MILLIS = 130

/**
 * Espera, tras el hundimiento, antes de ejecutar una acción que cambia de pantalla: deja ver el inicio
 * del rebote de regreso. En total la acción ocurre unos 0,3 s después del toque.
 */
private const val BOUNCE_ACTION_DELAY_MILLIS = 170L

/**
 * Estado visual del rebote al tocar un elemento. Es estado de animación, no de pantalla: solo guarda
 * la escala que se está dibujando y vive mientras el elemento esté en composición.
 */
@Stable
class BounceState internal constructor(
    internal val scale: Animatable<Float, AnimationVector1D>,
    private val scope: CoroutineScope
) {
    /** Evita que varios toques durante la espera ejecuten la acción diferida más de una vez. */
    private var actionPending = false

    /**
     * Hunde el elemento y lo devuelve con un resorte que sobrepasa un poco su tamaño, como en iOS.
     *
     * @param afterPress Acción que se ejecuta cuando el rebote ya se alcanzó a ver. Se usa para las
     *     acciones que abren otra pantalla, que de lo contrario ocultarían la animación al instante.
     */
    fun bounce(afterPress: (() -> Unit)? = null) {
        if (afterPress != null && actionPending) return
        if (afterPress != null) actionPending = true
        scope.launch {
            scale.animateTo(BOUNCE_PRESSED_SCALE, tween(BOUNCE_PRESS_MILLIS))
            // El regreso corre en paralelo: la acción no espera a que el resorte termine de oscilar.
            launch {
                scale.animateTo(
                    1f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            if (afterPress != null) {
                delay(BOUNCE_ACTION_DELAY_MILLIS)
                actionPending = false
                afterPress()
            }
        }
    }
}

/** Crea el estado de rebote de un elemento; se usa junto con [bounce] cuando el clic ya lo maneja otro componente. */
@Composable
fun rememberBounceState(): BounceState {
    val scope = rememberCoroutineScope()
    return remember { BounceState(Animatable(1f), scope) }
}

/** Dibuja la escala del rebote; graphicsLayer evita medir de nuevo el elemento en cada cuadro. */
fun Modifier.bounce(state: BounceState): Modifier = graphicsLayer {
    scaleX = state.scale.value
    scaleY = state.scale.value
}

/**
 * Hace clicable un elemento y lo hace rebotar al tocarlo. Reemplaza el resaltado gris por el rebote,
 * que es la respuesta táctil de las apps actuales en botones pequeños como los de una reseña.
 *
 * @param enabled Permite desactivar el clic; desactivado tampoco rebota.
 * @param role Rol anunciado a los lectores de pantalla.
 * @param waitForBounce Retrasa la acción hasta que el rebote se vea; para acciones que abren otra pantalla.
 * @param onClick Acción solicitada al tocar el elemento.
 */
fun Modifier.bounceClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    waitForBounce: Boolean = false,
    onClick: () -> Unit
): Modifier = composed {
    val state = rememberBounceState()
    val interactionSource = remember { MutableInteractionSource() }
    // La corrutina del rebote puede ejecutar la acción después de una recomposición.
    val currentOnClick by rememberUpdatedState(onClick)
    this
        .bounce(state)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = {
                if (waitForBounce) {
                    state.bounce(afterPress = { currentOnClick() })
                } else {
                    state.bounce()
                    currentOnClick()
                }
            }
        )
}

/** Muestra un elemento con rebote al tocarlo para comprobar la escala en la vista previa interactiva. */
@Preview(showBackground = true)
@Composable
fun BounceClickablePreview() {
    DevicersAppTheme {
        val colors = LocalDevicersColors.current
        Text(
            text = stringResource(R.string.review_show_more),
            color = colors.textOnPrimary,
            modifier = Modifier
                .padding(16.dp)
                .bounceClickable {}
                .background(colors.primary, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
