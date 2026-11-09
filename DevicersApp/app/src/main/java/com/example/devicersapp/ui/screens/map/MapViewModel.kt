package com.example.devicersapp.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.location.LocationProvider
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.MapReviewFilters
import com.example.devicersapp.ui.models.MapReviewPreview
import com.example.devicersapp.ui.models.applyMapFilters
import com.example.devicersapp.ui.models.mapCategoryOptions
import com.example.devicersapp.ui.models.ReviewCluster
import com.example.devicersapp.ui.models.ReviewLocation
import com.example.devicersapp.ui.models.SpiderfyNode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.sin

/**
 * Coordina todo lo que la pantalla necesita saber, pero no dibuja el mapa por sí mismo.
 * Pide las reseñas al repositorio y guarda el resultado en MapState.
 * Agrupa reseñas en clústeres y calcula el despliegue en espiral.
 * Aplica los filtros en memoria y prepara el panel de la reseña que se toca.
 */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val reviews: ReviewRepository,
    private val locationProvider: LocationProvider,
    private val follows: FollowRepository,
    private val users: UserRepository,
    private val products: ProductRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state.asStateFlow()

    /** Autores que sigue el usuario; se consulta una vez y alimenta el filtro de seguidos. */
    private var followedUserIds: Set<Int> = emptySet()

    init {
        viewModelScope.launch {
            followedUserIds = try {
                follows.getFollowedUserIds(users.getAuthenticatedUser().id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                emptySet()
            }
            if (_state.value.filters.onlyFollowing) refreshVisibleReviews()
        }
        viewModelScope.launch {
            val result = reviews.getRecentMapReviews()
            if (result.isSuccess) {
                val recentReviews = result.getOrThrow()
                _state.update {
                    it.copy(
                        reviews = recentReviews,
                        categoryOptions = recentReviews.mapCategoryOptions(),
                        loading = false
                    )
                }
                refreshVisibleReviews()
            } else {
                _state.update {
                    it.copy(
                        loading = false,
                        error = true
                    )
                }
            }
        }
    }

    /**
     * Decide si la pantalla debe preguntarle a Android por el permiso de ubicación.
     */
    fun onMapOpened(): Boolean {
        if (_state.value.locationRequested) return false
        _state.update { it.copy(locationRequested = true) }
        if (locationProvider.hasPermission()) {
            centerMap()
            return false
        }
        return true
    }

    /**
     * Recibe la respuesta al diálogo de permisos de Android.
     */
    fun onPermissionResult(granted: Boolean) {
        _state.update { it.copy(permissionDenied = !granted) }
        if (granted) centerMap() else centerOnBogota()
    }

    /**
     * Centra el mapa en la posición actual o en Bogotá si no hay permisos.
     */
    fun centerMap() {
        viewModelScope.launch {
            val point = locationProvider.getCurrentLocation()
            _state.update {
                it.copy(
                    userLocation = point,
                    permissionDenied = !locationProvider.hasPermission(),
                    cameraTarget = point ?: BOGOTA,
                    cameraZoom = if (point == null) 10.0 else 14.0,
                    cameraRequest = it.cameraRequest + 1
                )
            }
        }
    }

    /** Restablece el destino predeterminado cuando Android rechaza el permiso. */
    private fun centerOnBogota() {
        _state.update {
            it.copy(
                userLocation = null,
                cameraTarget = BOGOTA,
                cameraZoom = 10.0,
                cameraRequest = it.cameraRequest + 1
            )
        }
    }

    /** Cambia entre el mapa de Devicers y la imagen satelital. */
    fun toggleSatellite() {
        _state.update { it.copy(satellite = !it.satellite) }
    }

    /** Pide al mapa que vuelva a orientar el norte hacia arriba. */
    fun orientNorth() {
        _state.update { it.copy(northRequest = it.northRequest + 1) }
    }

    /** Guarda la orientación que comunica el mapa para girar la brújula. */
    fun onBearingChanged(bearing: Float) {
        _state.update { it.copy(bearing = bearing) }
    }

    /** Abre o cierra el panel de filtros. */
    fun toggleFilters() {
        _state.update { it.copy(filtersVisible = !it.filtersVisible) }
    }

    /** Guarda los filtros elegidos y vuelve a calcular lo que se dibuja en el mapa. */
    fun onFiltersChanged(filters: MapReviewFilters) {
        _state.update { it.copy(filters = filters) }
        refreshVisibleReviews()
    }

    /** Restablece todos los filtros a sus valores por defecto. */
    fun clearFilters() {
        onFiltersChanged(MapReviewFilters())
    }

    /**
     * Recalcula clústeres, marcadores y mapa de calor con las reseñas que cumplen los filtros.
     * Cierra la espiral abierta y el panel de una reseña que haya quedado oculta.
     */
    private fun refreshVisibleReviews() {
        val current = _state.value
        val visible = current.reviews.applyMapFilters(current.filters, followedUserIds)
        val (clusters, individuals) = computeClusters(visible)
        val visibleIds = visible.map { it.review.id }.toSet()
        _state.update {
            it.copy(
                clusters = clusters,
                individualReviews = individuals,
                geoJson = generateGeoJson(visible),
                activeClusterId = null,
                spiderfyNodes = emptyList(),
                selectedReview = it.selectedReview?.takeIf { selected ->
                    selected.mapReview.review.id in visibleIds
                }
            )
        }
    }

    /**
     * Muestra el panel de la reseña tocada, ya sea un marcador suelto o uno de la espiral,
     * y consulta en paralelo el nombre del producto y del autor.
     */
    fun onReviewClicked(mapReview: MapReview) {
        val reviewId = mapReview.review.id
        _state.update { it.copy(selectedReview = MapReviewPreview(mapReview = mapReview)) }
        viewModelScope.launch {
            val product = async { products.getProductById(mapReview.review.articleId).getOrNull() }
            val author = async {
                try {
                    users.getById(mapReview.review.userId)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    null
                }
            }
            val productName = product.await()?.name
            val authorName = author.await()?.username
            _state.update {
                val selected = it.selectedReview
                // Si la persona ya tocó otra reseña, esta respuesta llega tarde y se descarta.
                if (selected == null || selected.mapReview.review.id != reviewId) return@update it
                it.copy(
                    selectedReview = selected.copy(
                        productName = productName,
                        authorName = authorName,
                        loading = false
                    )
                )
            }
        }
    }

    /** Cierra el panel de la reseña seleccionada. */
    fun dismissReviewPreview() {
        _state.update { it.copy(selectedReview = null) }
    }

    /** Convierte la lista de reseñas al formato GeoJSON para clústeres y heatmaps. */
    private fun generateGeoJson(reviews: List<MapReview>): String {
        val features = reviews.joinToString(",") { mapReview ->
            val reviewId = mapReview.review.id
            val category = mapReview.review.article?.categoryName ?: "General"
            val categoryId = mapReview.review.article?.categoryId ?: 0

            """
            {
              "type": "Feature",
              "geometry": {
                "type": "Point",
                "coordinates": [${mapReview.location.longitude}, ${mapReview.location.latitude}]
              },
              "properties": {
                "id": $reviewId,
                "categoryId": $categoryId,
                "category": "$category"
              }
            }
            """.trimIndent()
        }

        return """
        {
          "type": "FeatureCollection",
          "features": [$features]
        }
        """.trimIndent()
    }

    /**
     * Agrupa reseñas cercanas en clústeres según el umbral configurado.
     */
    private fun computeClusters(
        reviews: List<MapReview>,
        thresholdDegrees: Double = CLUSTER_DISTANCE_THRESHOLD
    ): Pair<List<ReviewCluster>, List<MapReview>> {
        val visited = BooleanArray(reviews.size)
        val clusters = mutableListOf<ReviewCluster>()
        val individuals = mutableListOf<MapReview>()

        for (i in reviews.indices) {
            if (visited[i]) continue
            visited[i] = true

            val group = mutableListOf(reviews[i])
            for (j in i + 1 until reviews.size) {
                if (visited[j]) continue
                val dLat = reviews[i].location.latitude - reviews[j].location.latitude
                val dLon = reviews[i].location.longitude - reviews[j].location.longitude
                val distanceSquared = dLat * dLat + dLon * dLon

                if (distanceSquared <= thresholdDegrees * thresholdDegrees) {
                    visited[j] = true
                    group.add(reviews[j])
                }
            }

            if (group.size > 1) {
                val avgLat = group.map { it.location.latitude }.average()
                val avgLon = group.map { it.location.longitude }.average()
                clusters.add(
                    ReviewCluster(
                        id = "cluster_${reviews[i].review.id}",
                        center = ReviewLocation(avgLat, avgLon),
                        reviews = group
                    )
                )
            } else {
                individuals.add(reviews[i])
            }
        }
        return Pair(clusters, individuals)
    }

    /**
     * Calcula la posición en espiral de Arquímedes para un clúster seleccionado.
     */
    fun onClusterClicked(cluster: ReviewCluster) {
        if (_state.value.activeClusterId == cluster.id) {
            dismissSpiderfy()
            return
        }

        val nodes = cluster.reviews.mapIndexed { index, mapReview ->
            val angle = index * SPIDERFY_ANGLE_SEPARATION
            val radius = SPIDERFY_BASE_RADIUS + (index * SPIDERFY_RADIUS_STEP)
            val newLat = cluster.center.latitude + (radius * sin(angle))
            val newLon = cluster.center.longitude + (radius * cos(angle))

            SpiderfyNode(
                review = mapReview,
                initialLocation = cluster.center,
                targetLocation = ReviewLocation(newLat, newLon)
            )
        }

        _state.update {
            it.copy(
                activeClusterId = cluster.id,
                spiderfyNodes = nodes
            )
        }
    }

    /** Oculta el despliegue en espiral. */
    fun dismissSpiderfy() {
        _state.update {
            it.copy(
                activeClusterId = null,
                spiderfyNodes = emptyList()
            )
        }
    }

    /** Actualiza el zoom actual para la transición visual. */
    fun onZoomChanged(newZoom: Double) {
        _state.update { it.copy(cameraZoom = newZoom) }
    }

    companion object {
        // Coordenada por defecto
        val BOGOTA = ReviewLocation(4.6097, -74.0817)

        // Configuración de Agrupación (Clustering)
        // ~1.5 km (~0.015 grados). Reducir a 0.0035 para ~350 metros.
        const val CLUSTER_DISTANCE_THRESHOLD = 0.015

        // Configuración de Despliegue en Espiral (Spiderfy)
        const val SPIDERFY_ANGLE_SEPARATION = 0.75 // Paso angular en radianes
        const val SPIDERFY_BASE_RADIUS = 0.00065   // Radio inicial
        const val SPIDERFY_RADIUS_STEP = 0.00015   // Incremento por cada nodo adicional
    }
}