package com.example.devicersapp.ui.screens.map.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.BuildConfig
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.ReviewCluster
import com.example.devicersapp.ui.screens.map.MapState
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.maptiler.maptilersdk.MTConfig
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
 * @param onClusterClick Avisa cuando se pulsa un grupo para abrir o cerrar la espiral.
 * @param onReviewClick Avisa cuando se pulsa una reseña individual.
 * @param onZoomChanged Comunica cambios en el zoom para alternar entre calor y marcadores.
 * @param modifier Tamaño y disposición del mapa dentro de su contenedor.
 */
@Composable
fun ReviewMap(
    state: MapState,
    onBearingChanged: (Float) -> Unit = {},
    onClusterClick: (ReviewCluster) -> Unit = {},
    onReviewClick: (MapReview) -> Unit = {},
    onZoomChanged: (Double) -> Unit = {},
    modifier: Modifier = Modifier
) {

    // Asignar inmediatamente antes de que cualquier vista de MapTiler se instancie
    MTConfig.apiKey = BuildConfig.MAPTILER_API_KEY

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
                        // Al preparar el estilo de nuevo, reiniciamos la cámara solicitada.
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
                if (event == MTEvent.ON_ZOOM || event == MTEvent.ON_ZOOM_END) {
                    scope.launch { onZoomChanged(controller.getZoom()) }
                }
            }
        }
        // Al salir, el controlador deja de enviar eventos a esta vista.
        onDispose { controller.delegate = null }
    }

    // Cuando el mapa está listo, comparamos lo que ya tiene con la información de la pantalla.
    // Así solo cambiamos la cámara cuando realmente hay algo nuevo que aplicar.
    SideEffect {
        if (ready) {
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

    // Con zoom menor a 11.5 se considera vista lejana para activar el mapa de calor.
    val isZoomOut = state.cameraZoom < 11.5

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
            // Posición actual del usuario.
            state.userLocation?.let { location ->
                key("user_location", controller) {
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

            // Al alejar el mapa se muestra el mapa de calor en las zonas con reseñas.
            if (isZoomOut) {
                state.individualReviews.forEach { mapReview ->
                    key("heat_ind_${mapReview.review.id}", controller) {
                        MTCustomAnnotationView(
                            controller = controller,
                            coordinates = LngLat(
                                mapReview.location.longitude,
                                mapReview.location.latitude
                            )
                        ) {
                            ReviewHeatmapBlob(visible = true, intensity = 1)
                        }
                    }
                }

                state.clusters.forEach { cluster ->
                    key("heat_cluster_${cluster.id}", controller) {
                        MTCustomAnnotationView(
                            controller = controller,
                            coordinates = LngLat(
                                cluster.center.longitude,
                                cluster.center.latitude
                            )
                        ) {
                            ReviewHeatmapBlob(visible = true, intensity = cluster.reviews.size)
                        }
                    }
                }
            }

            // Al acercar el mapa se muestran los marcadores por categoría y los grupos.
            if (!isZoomOut) {
                // Marcadores individuales con el ícono de su categoría.
                state.individualReviews.forEach { mapReview ->
                    key("review_${mapReview.review.id}", controller) {
                        MTCustomAnnotationView(
                            controller = controller,
                            coordinates = LngLat(
                                mapReview.location.longitude,
                                mapReview.location.latitude
                            )
                        ) {
                            ReviewCategoryMarker(
                                categoryId = mapReview.review.article?.categoryId,
                                categoryName = mapReview.review.article?.categoryName,
                                onClick = { onReviewClick(mapReview) }
                            )
                        }
                    }
                }

                // Grupos de reseñas representados con el logo de Devicers y su cantidad.
                state.clusters.forEach { cluster ->
                    key(cluster.id, controller) {
                        MTCustomAnnotationView(
                            controller = controller,
                            coordinates = LngLat(
                                cluster.center.longitude,
                                cluster.center.latitude
                            )
                        ) {
                            ClusterMarker(
                                count = cluster.reviews.size,
                                onClick = { onClusterClick(cluster) }
                            )
                        }
                    }
                }

                // Reseñas desplegadas en espiral alrededor del grupo seleccionado.
                state.spiderfyNodes.forEach { node ->
                    key("spider_${node.review.review.id}", controller) {
                        MTCustomAnnotationView(
                            controller = controller,
                            coordinates = LngLat(
                                node.targetLocation.longitude,
                                node.targetLocation.latitude
                            )
                        ) {
                            AnimatedVisibility(
                                visible = true,
                                enter = scaleIn(animationSpec = tween(durationMillis = 300)) +
                                        fadeIn(animationSpec = tween(durationMillis = 300))
                            ) {
                                ReviewCategoryMarker(
                                    categoryId = node.review.review.article?.categoryId,
                                    categoryName = node.review.review.article?.categoryName,
                                    onClick = { onReviewClick(node.review) }
                                )
                            }
                        }
                    }
                }
            }
        }
        // Cubrimos temporalmente el mapa mientras se aplican nuestros colores. Si la preparación
        // falla, esta misma zona muestra el mensaje de error del proveedor.
        if (!ready) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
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
 * Recuerda qué movimiento ya se envió a MapTiler para no repetirlo innecesariamente.
 */
private class RenderedMap {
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