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
 * Muestra las calles con la paleta Devicers y la vista satelital con el estilo original de MapTiler.
 * Los controles y marcadores de reseñas conservan los colores de la aplicación en ambas vistas.
 * Recibe del estado las reseñas ya consultadas y el lugar al que debe moverse el mapa.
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
    val controller = remember(colors.isDarkTheme, state.satellite) { MTMapViewController(context) }
    val variant = MTMapStyleVariant.DEFAULT_VARIANT
    val referenceStyle = if (state.satellite) {
        MTMapReferenceStyle.CUSTOM(
            URL("https://api.maptiler.com/maps/hybrid-v4/style.json?key=${BuildConfig.MAPTILER_API_KEY}")
        )
    } else {
        MTMapReferenceStyle.STREETS
    }

    var ready by remember(controller, variant) { mutableStateOf(false) }
    var mapError by remember(controller, variant) { mutableStateOf(false) }
    val rendered = remember(controller) { RenderedMap() }

    DisposableEffect(controller, variant) {
        MTConfig.apiKey = BuildConfig.MAPTILER_API_KEY
        controller.delegate = object : MTMapViewDelegate {
            override fun onMapViewInitialized() {
                scope.launch {
                    try {
                        // El estilo híbrido conserva sus etiquetas, iconos y vías originales.
                        if (!state.satellite) {
                            applyDevicersMapColors(
                                style = checkNotNull(controller.style),
                                variant = variant,
                                colors = colors
                            )
                        }
                        rendered.cameraRequest = -1
                        ready = true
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
        onDispose { controller.delegate = null }
    }

    SideEffect {
        if (ready) {
            if (rendered.northRequest != state.northRequest) {
                controller.resetNorth(null)
                rendered.northRequest = state.northRequest
            }
            if (rendered.cameraRequest != state.cameraRequest) {
                controller.flyTo(
                    MTCameraOptions(
                        center = LngLat(
                            state.cameraTarget.longitude,
                            state.cameraTarget.latitude
                        ),
                        zoom = state.cameraZoom,
                        bearing = 0.0,
                        pitch = 0.0
                    ),
                    null
                )
                rendered.cameraRequest = state.cameraRequest
            }
        }
    }

    // Compara el zoom actual con el umbral parametrizado en ReviewMapDefaults.
    val isZoomOut = state.cameraZoom <= ReviewMapDefaults.ZOOM_HEATMAP_THRESHOLD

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
                            ),
                            anchor = Alignment.BottomCenter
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
                            ),
                            anchor = Alignment.BottomCenter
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
                            ),
                            anchor = Alignment.Center
                        ) {
                            AnimatedVisibility(
                                visible = true,
                                enter = scaleIn(animationSpec = tween(durationMillis = 300)) +
                                        fadeIn(animationSpec = tween(durationMillis = 300))
                            ) {
                                ReviewCategoryMarker(
                                    categoryId = node.review.review.article?.categoryId,
                                    categoryName = node.review.review.article?.categoryName,
                                    onClick = { onReviewClick(node.review) },
                                    showPointer = false
                                )
                            }
                        }
                    }
                }
            }
        }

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
 * Configuración general del mapa para modificar fácilmente el comportamiento visual.
 */
object ReviewMapDefaults {
    // El umbral está incluido: hasta este zoom se muestra calor; por encima, clústeres y marcadores.
    const val ZOOM_HEATMAP_THRESHOLD = 3.0
}

/**
 * Recuerda qué movimiento ya se envió a MapTiler para no repetirlo innecesariamente.
 */
private class RenderedMap {
    var cameraRequest = -1
    var northRequest = 0
}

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
