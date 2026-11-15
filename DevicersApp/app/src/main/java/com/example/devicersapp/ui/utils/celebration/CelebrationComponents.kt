package com.example.devicersapp.ui.utils.celebration

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.theme.DevicersAppTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Partículas que se dibujan por defecto; bastan para llenar la pantalla sin saturarla. */
private const val DEFAULT_PARTICLE_COUNT = 36

/** Tiempo que tarda una partícula en cruzar la pantalla de arriba abajo. */
private const val DEFAULT_FALL_DURATION_MILLIS = 4_000

/** Retraso máximo de salida, en caídas completas, para que las partículas no aparezcan todas a la vez. */
private const val MAX_START_DELAY = 1f

/** Caídas que dura la animación continua; equivalen a una hora, más de lo que alguien deja abierta una celebración. */
private const val REPEAT_CYCLES = 900f

/** Momento de la animación que muestran las vistas previas de Android Studio, donde nada se mueve. */
private const val PREVIEW_TIME = 1.4f

/**
 * Datos aleatorios de una partícula; se calculan una sola vez para que su recorrido sea estable.
 *
 * @param drawableIndex Posición de la imagen dentro de la lista recibida.
 * @param horizontalFraction Columna de caída, como fracción del ancho disponible.
 * @param startDelay Retraso de salida, en caídas completas.
 * @param sizeDp Tamaño de la imagen.
 * @param swayDp Amplitud del vaivén horizontal.
 * @param swayCycles Vaivenes completos durante una caída.
 * @param initialRotation Giro inicial en grados.
 * @param turns Vueltas completas durante una caída; el signo decide el sentido.
 */
private data class CelebrationParticle(
    val drawableIndex: Int,
    val horizontalFraction: Float,
    val startDelay: Float,
    val sizeDp: Float,
    val swayDp: Float,
    val swayCycles: Float,
    val initialRotation: Float,
    val turns: Float
)

/**
 * Dibuja imágenes que caen girando, como confeti o copos de nieve, encima del contenido que la rodea.
 *
 * Toda la animación ocurre en la fase de dibujo de un único Canvas, así que no recompone la pantalla
 * en cada fotograma. Si la persona desactivó las animaciones en Accesibilidad, no se dibuja nada.
 *
 * @param particleResIds Imágenes de `res/drawable` que se reparten entre las partículas.
 * @param modifier Modificador aplicado al área de dibujo, que por defecto ocupa todo su contenedor.
 * @param particleCount Cantidad de partículas.
 * @param fallDurationMillis Tiempo que tarda una partícula en cruzar el área.
 * @param repeat `true` mantiene la lluvia mientras el componente esté visible; `false` la deja caer una sola vez.
 * @param onFinished Aviso al terminar la caída única, o de inmediato si las animaciones están desactivadas.
 */
@Composable
fun CelebrationParticles(
    @DrawableRes particleResIds: List<Int>,
    modifier: Modifier = Modifier,
    particleCount: Int = DEFAULT_PARTICLE_COUNT,
    fallDurationMillis: Int = DEFAULT_FALL_DURATION_MILLIS,
    repeat: Boolean = true,
    onFinished: () -> Unit = {}
) {
    if (particleResIds.isEmpty()) return
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    // Conserva la última acción recibida aunque el padre se recomponga durante la animación.
    val currentOnFinished by rememberUpdatedState(onFinished)
    // La escala 0 corresponde a "Quitar animaciones"; además, sin ella el bucle terminaría al instante sin pausa.
    val animationsEnabled = remember(context) {
        isPreview || Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
    if (!animationsEnabled) {
        // Sin movimiento no hay nada que esperar: la pantalla puede retirar las partículas enseguida.
        LaunchedEffect(Unit) { currentOnFinished() }
        return
    }

    val painters = particleResIds.map { painterResource(it) }
    val particles = remember(particleCount, particleResIds.size) {
        List(particleCount) {
            CelebrationParticle(
                drawableIndex = Random.nextInt(particleResIds.size),
                horizontalFraction = Random.nextFloat(),
                startDelay = Random.nextFloat() * MAX_START_DELAY,
                sizeDp = 14f + Random.nextFloat() * 14f,
                swayDp = 8f + Random.nextFloat() * 24f,
                swayCycles = 0.5f + Random.nextFloat() * 1.5f,
                initialRotation = Random.nextFloat() * 360f,
                turns = (Random.nextFloat() * 2f - 1f) * 2f
            )
        }
    }
    // El tiempo se mide en caídas completas: 1 equivale a fallDurationMillis.
    val time = remember { Animatable(0f) }
    val totalCycles = if (repeat) REPEAT_CYCLES else 1f + MAX_START_DELAY
    LaunchedEffect(repeat, fallDurationMillis) {
        time.snapTo(0f)
        time.animateTo(
            targetValue = totalCycles,
            animationSpec = tween(
                durationMillis = (totalCycles * fallDurationMillis).toInt(),
                easing = LinearEasing
            )
        )
        currentOnFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val currentTime = if (isPreview) PREVIEW_TIME else time.value
        particles.forEach { particle ->
            val elapsed = currentTime - particle.startDelay
            if (elapsed < 0f) return@forEach
            // En la lluvia continua cada partícula vuelve a salir por arriba al terminar su caída.
            val phase = if (repeat) elapsed % 1f else elapsed
            if (phase > 1f) return@forEach

            val particleSize = particle.sizeDp.dp.toPx()
            val sway = sin(phase * particle.swayCycles * 2f * PI.toFloat()) * particle.swayDp.dp.toPx()
            val centerX = particle.horizontalFraction * size.width + sway
            // Empieza justo encima del área y termina justo debajo, para entrar y salir sin cortes.
            val centerY = -particleSize + phase * (size.height + 2f * particleSize)
            translate(
                left = centerX - particleSize / 2f,
                top = centerY - particleSize / 2f
            ) {
                rotate(
                    degrees = particle.initialRotation + phase * particle.turns * 360f,
                    pivot = Offset(particleSize / 2f, particleSize / 2f)
                ) {
                    with(painters[particle.drawableIndex]) {
                        draw(Size(particleSize, particleSize))
                    }
                }
            }
        }
    }
}

/**
 * Adorno de una festividad que se coloca sobre la esquina superior izquierda del logo, como un gorro ladeado.
 * Es decorativo: el saludo de la bienvenida ya anuncia la festividad a los lectores de pantalla.
 *
 * @param holiday Festividad cuyo adorno se dibuja.
 * @param modifier Modificador aplicado a la imagen; el padre decide su alineación.
 */
@Composable
fun HolidayAccessory(
    holiday: Holiday,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(holiday.accessoryResId),
        contentDescription = null,
        modifier = modifier
            // Sobresale del logo hacia arriba y a la izquierda para parecer puesto sobre el ícono.
            .offset(x = (-10).dp, y = (-16).dp)
            .size(34.dp)
            .rotate(-18f)
    )
}

/** Muestra un instante de la lluvia de confeti; la vista previa no anima. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 480
)
fun CelebrationParticlesPreview() {
    DevicersAppTheme {
        CelebrationParticles(
            particleResIds = listOf(
                R.drawable.confetti_strip,
                R.drawable.confetti_circle,
                R.drawable.confetti_triangle,
                R.drawable.confetti_star,
                R.drawable.confetti_squiggle
            )
        )
    }
}

/** Muestra el gorro navideño con el giro y el desplazamiento que usa sobre el logo. */
@Composable
@Preview(showBackground = true)
fun HolidayAccessoryPreview() {
    DevicersAppTheme {
        Box(modifier = Modifier.padding(24.dp)) {
            HolidayAccessory(holiday = Holiday.CHRISTMAS)
        }
    }
}
