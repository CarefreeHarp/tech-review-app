package com.example.devicersapp.ui.screens.map

import com.example.devicersapp.ui.models.MapCategoryOption
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.MapReviewFilters
import com.example.devicersapp.ui.models.MapReviewPreview
import com.example.devicersapp.ui.models.ReviewLocation
import com.example.devicersapp.ui.models.ReviewCluster
import com.example.devicersapp.ui.models.SpiderfyNode

/**
 * Guarda una fotografía de lo que la pantalla necesita mostrar en un momento dado.
 * El ViewModel crea una nueva versión cuando cambia algún dato; la vista la observa.
 *
 * @param reviews Reseñas con ubicación, obtenidas al entrar; no se actualizan en tiempo real.
 * @param loading Indica que la consulta inicial sigue en curso.
 * @param error Indica que la consulta de reseñas falló.
 * @param cameraTarget Lugar hacia el que debe mirar el mapa; inicialmente es Bogotá.
 * @param cameraZoom Qué tan cerca se debe ver ese lugar.
 * @param cameraRequest Contador que permite repetir el movimiento incluso si el punto no cambia.
 * @param locationRequested Evita volver a iniciar la solicitud de permiso en esta pantalla.
 * @param userLocation Última posición obtenida, sin seguimiento continuo.
 * @param permissionDenied Indica que no se concedió el permiso de ubicación.
 * @param satellite Selecciona la vista satelital en lugar del mapa de Devicers.
 * @param northRequest Solicita volver a orientar el mapa hacia el norte.
 * @param bearing Orientación actual del mapa para mostrar la brújula.
 * @param filters Filtros activos; los clústeres y el mapa de calor solo usan las reseñas que los cumplen.
 * @param categoryOptions Categorías presentes en las reseñas cargadas, ofrecidas como filtro.
 * @param filtersVisible Indica si el panel de filtros está abierto.
 * @param selectedReview Reseña tocada en el mapa, mostrada en un panel pequeño.
 */
data class MapState(
    val reviews: List<MapReview> = emptyList(),
    val geoJson: String = "",
    val clusters: List<ReviewCluster> = emptyList(),
    val individualReviews: List<MapReview> = emptyList(),
    val spiderfyNodes: List<SpiderfyNode> = emptyList(),
    val activeClusterId: String? = null,
    val loading: Boolean = true,
    val error: Boolean = false,
    val cameraTarget: ReviewLocation = ReviewLocation(4.6097, -74.0817),
    val cameraZoom: Double = 10.0,
    val cameraRequest: Int = 0,
    val locationRequested: Boolean = false,
    val userLocation: ReviewLocation? = null,
    val permissionDenied: Boolean = false,
    val satellite: Boolean = false,
    val northRequest: Int = 0,
    val bearing: Float = 0f,
    val filters: MapReviewFilters = MapReviewFilters(),
    val categoryOptions: List<MapCategoryOption> = emptyList(),
    val filtersVisible: Boolean = false,
    val selectedReview: MapReviewPreview? = null
)
