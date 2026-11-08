package com.example.devicersapp.ui.screens.map.components

import androidx.compose.foundation.background
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.BuildConfig
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.screens.map.MapState
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.annotations.MTMarker
import com.maptiler.maptilersdk.annotations.MTCustomAnnotationView
import com.maptiler.maptilersdk.events.MTEvent
import com.maptiler.maptilersdk.map.LngLat
import com.maptiler.maptilersdk.map.MTMapOptions
import com.maptiler.maptilersdk.map.MTMapView
import com.maptiler.maptilersdk.map.MTMapViewController
import com.maptiler.maptilersdk.map.MTMapViewDelegate
import com.maptiler.maptilersdk.map.options.MTCameraOptions
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTMapStyleVariant
import com.maptiler.maptilersdk.map.types.MTData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.net.URL

/**
 * Muestra el mapa de MapTiler con los colores de Devicers y los marcadores de las reseñas.
 * Recibe del estado las reseñas ya consultadas y el lugar al que debe moverse el mapa. Aquí
 * no se consultan ni se eligen las reseñas: el ViewModel las recibe a través del repositorio.
 * Este componente prepara la apariencia del mapa y le indica a MapTiler dónde dibujar cada punto.
 *
 * @param state Reseñas y último encuadre solicitado por la pantalla.
 * @param onBearingChanged Comunica la orientación del mapa para dibujar la brújula.
 * @param modifier Tamaño y disposición del mapa dentro de su contenedor.
 */
@Composable
fun ReviewMap(
    state: MapState,
    onBearingChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalDevicersColors.current
    val scope = rememberCoroutineScope()
    // El controlador nos permite darle instrucciones a MapTiler, como mover la cámara.
    // Si cambia el tema claro u oscuro, se crea otro para volver a aplicar los colores correctos.
    val controller = remember(colors.isDarkTheme, state.satellite) { MTMapViewController(context) }
    val variant = MTMapStyleVariant.DEFAULT_VARIANT
    val referenceStyle = if (state.satellite) {
        MTMapReferenceStyle.CUSTOM(
            URL("https://api.maptiler.com/maps/hybrid-v4/style.json?key=${BuildConfig.MAPTILER_API_KEY}")
        )
    } else {
        MTMapReferenceStyle.STREETS
    }
    // El mapa aún no está listo para mostrarse hasta que sus colores se hayan adaptado.
    var ready by remember(controller, variant) { mutableStateOf(false) }
    var mapError by remember(controller, variant) { mutableStateOf(false) }
    val rendered = remember(controller) { RenderedMap() }

    // El delegado es la forma en que MapTiler nos avisa, por ejemplo, que terminó de iniciar.
    // Al recibir ese aviso podemos empezar a preparar los colores del mapa.
    DisposableEffect(controller, variant) {
        // Esta clave identifica el proyecto ante MapTiler; se leyó de la configuración local.
        MTConfig.apiKey = BuildConfig.MAPTILER_API_KEY
        controller.delegate = object : MTMapViewDelegate {
            override fun onMapViewInitialized() {
                scope.launch {
                    try {
                        val style = checkNotNull(controller.style)
                        // Un estilo describe cómo se ve el mapa. Pedimos el de calles para saber
                        // qué partes contiene y poder cambiar sus colores por los de Devicers.
                        // Las fotografías satelitales mantienen sus colores originales.
                        if (state.satellite) {
                            applySatelliteLabelColors(
                                style = style,
                                styleUrl = (referenceStyle as MTMapReferenceStyle.CUSTOM).url,
                                colors = colors
                            )
                            ready = true
                            return@launch
                        }
                        applyDevicersMapColors(
                            style = style,
                            variant = variant,
                            colors = colors
                        )
                        // Al preparar el estilo de nuevo, también hay que volver a colocar los
                        // marcadores y aplicar el último encuadre solicitado por el ViewModel.
                        rendered.reviews = emptyList()
                        rendered.markers = emptyList()
                        rendered.cameraRequest = -1
                        ready = true
                    // Si la operación se cancela, dejamos que la cancelación continúe.
                    // Para otros errores mostramos el mensaje del proveedor del mapa.
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w("ReviewMap", "No se pudo adaptar el estilo: ${error.javaClass.simpleName}")
                        mapError = true
                    }
                }
            }

            override fun onEventTriggered(
                event: MTEvent,
                data: MTData?
            ) {
                if (event == MTEvent.ON_ROTATE || event == MTEvent.ON_ROTATE_END) {
                    scope.launch { onBearingChanged(controller.getBearing().toFloat()) }
                }
            }
        }
        // Al salir, el controlador deja de enviar eventos a esta vista.
        onDispose { controller.delegate = null }
    }

    // Cuando el mapa está listo, comparamos lo que ya tiene con la información de la pantalla.
    // Así solo cambiamos los marcadores o la cámara cuando realmente hay algo nuevo que aplicar.
    SideEffect {
        if (ready) {
            val style = controller.style
            if (style != null && rendered.reviews != state.reviews) {
                // Si la lista cambió, quitamos los marcadores anteriores antes de crear los nuevos.
                rendered.markers.forEach(style::removeMarker)
                // Cada elemento ya tiene ubicación: el DataSource seleccionó las reseñas válidas.
                rendered.markers = state.reviews.map { mapReview ->
                    // Cada marcador lleva el identificador de su reseña para poder distinguirlo.
                    // MapTiler espera primero longitud y después latitud; nuestro modelo las
                    // declara en el orden contrario, por eso aquí se pasan de esta manera.
                    MTMarker(
                        identifier = "review_${mapReview.review.id}",
                        _coordinates = LngLat(
                            mapReview.location.longitude,
                            mapReview.location.latitude
                        )
                    ).also {
                        it.color = colors.primary.toArgb()
                        style.addMarker(it)
                    }
                }
                rendered.reviews = state.reviews
            }
            if (rendered.northRequest != state.northRequest) {
                controller.resetNorth(null)
                rendered.northRequest = state.northRequest
            }
            // Aunque el destino sea igual, cada pulsación aumenta el contador: así podemos
            // centrar de nuevo después de que el usuario haya movido o girado el mapa.
            if (rendered.cameraRequest != state.cameraRequest) {
                controller.flyTo(
                    MTCameraOptions(
                        center = LngLat(
                            state.cameraTarget.longitude,
                            state.cameraTarget.latitude
                        ),
                        zoom = state.cameraZoom,
                        // Además de centrar y acercar, devuelve norte arriba y elimina la inclinación.
                        bearing = 0.0,
                        pitch = 0.0
                    ),
                    null
                )
                rendered.cameraRequest = state.cameraRequest
            }
        }
    }

    Box(modifier = modifier) {
        key(controller) {
            MTMapView(
                referenceStyle = referenceStyle,
                options = MTMapOptions(
                    center = LngLat(
                        -74.0817,
                        4.6097
                    ),
                    zoom = 10.0
                ),
                controller = controller,
                modifier = Modifier.fillMaxSize(),
                styleVariant = variant
            )
        }
        // El SDK coloca el indicador sobre la coordenada y lo mantiene alineado al mover el mapa.
        if (ready) {
            state.userLocation?.let { location ->
                key(controller) {
                    MTCustomAnnotationView(
                        controller = controller,
                        coordinates = LngLat(
                            location.longitude,
                            location.latitude
                        )
                    ) {
                        CurrentLocationPoint()
                    }
                }
            }
        }
        // Cubrimos temporalmente el mapa mientras se aplican nuestros colores. Si la preparación
        // falla, esta misma zona muestra el mensaje de error del proveedor.
        if (!ready) {
            Box(
                modifier = Modifier.fillMaxSize().background(colors.background),
                contentAlignment = Alignment.Center
            ) {
                if (mapError) {
                    Text(
                        text = stringResource(R.string.map_provider_error),
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

/**
 * Recuerda qué marcadores y qué movimiento ya se enviaron a MapTiler.
 * Sirve para no repetir el mismo trabajo cada vez que Compose actualiza la pantalla.
 * Los datos de la pantalla siguen perteneciendo a MapState.
 */
private class RenderedMap {
    var reviews = emptyList<MapReview>()
    var markers = emptyList<MTMarker>()
    var cameraRequest = -1
    var northRequest = 0
}

/** Muestra el mapa de reseñas con el tema de la aplicación. */
@Preview(showBackground = true)
@Composable
fun ReviewMapPreview() {
    DevicersAppTheme {
        ReviewMap(
            state = MapState(),
            modifier = Modifier.fillMaxSize()
        )
    }
}
