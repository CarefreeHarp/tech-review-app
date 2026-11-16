package com.example.devicersapp.ui.screens.map

import androidx.compose.ui.unit.dp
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
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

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
                // La categoría del artículo es la fuente de verdad; las reseñas pueden no copiarla.
                val productsById = products.getProducts(includeInactive = true)
                    .getOrNull()
                    .orEmpty()
                    .associateBy { it.id }
                val recentReviews = result.getOrThrow().map { mapReview ->
                    val product = productsById[mapReview.review.articleId]
                    // Sin producto disponible no se utiliza una categoría copiada en la reseña.
                    mapReview.copy(
                        review = mapReview.review.copy(article = product)
                    )
                }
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
            refreshVisibleReviews()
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
        refreshVisibleReviews()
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
        val (clusters, individuals) = computeClusters(
            reviews = visible,
            thresholdDegrees = clusterRadiusForZoom(current.cameraZoom)
        )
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
                    mapReview.review.userId?.let { users.getById(it) }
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
     * Agrupa reseñas cercanas en clústeres según el radio calculado para el zoom actual.
     */
    private fun computeClusters(
        reviews: List<MapReview>,
        thresholdDegrees: Double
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
     * Despliega grupos pequeños en círculo y los grandes en una espiral con separación uniforme.
     * Calcula distancias visuales y las convierte a coordenadas Web Mercator según el zoom actual.
     * Las posiciones desplazadas solo sirven para presentar las reseñas; no cambian su ubicación real.
     */
    fun onClusterClicked(cluster: ReviewCluster) {
        if (_state.value.activeClusterId == cluster.id) {
            dismissSpiderfy()
            return
        }

        val count = cluster.reviews.size
        if (count == 0) return
        val spacing = SPIDERFY_MARKER_SPACING.value.toDouble()
        val minimumRadius = SPIDERFY_MINIMUM_RADIUS.value.toDouble()
        val offsets = mutableListOf<Pair<Double, Double>>()
        var spiralAngle = 0.0
        // Una vuelta completa deja espacio entre brazos, además del margen entre marcadores.
        val spiralGrowth = spacing * 1.2 / (2.0 * PI)
        val circleRadius = if (count > 1) {
            maxOf(
                minimumRadius,
                spacing / (2.0 * sin(PI / count))
            )
        } else {
            minimumRadius
        }

        // El SDK usa un mundo Mercator de 512 unidades visuales en el nivel de zoom cero.
        val worldSize = MAP_TILE_SIZE * 2.0.pow(_state.value.cameraZoom)
        val centerLatitude = cluster.center.latitude.coerceIn(
            -MERCATOR_MAX_LATITUDE,
            MERCATOR_MAX_LATITUDE
        )
        val centerLatitudeRadians = centerLatitude * PI / 180.0
        val centerMercatorY = ln(tan(PI / 4.0 + centerLatitudeRadians / 2.0))
        val nodes = cluster.reviews.mapIndexed { index, mapReview ->
            val offset = if (count <= SPIDERFY_CIRCLE_LIMIT) {
                val angle = -PI / 2.0 + index * 2.0 * PI / count
                Pair(
                    circleRadius * cos(angle),
                    circleRadius * sin(angle)
                )
            } else {
                var candidate: Pair<Double, Double>
                // Evita colisiones también entre brazos distintos de la espiral.
                do {
                    val radius = minimumRadius + spiralGrowth * spiralAngle
                    candidate = Pair(
                        radius * cos(spiralAngle),
                        radius * sin(spiralAngle)
                    )
                    spiralAngle += SPIDERFY_ANGLE_STEP
                } while (offsets.any { previous ->
                    hypot(
                        candidate.first - previous.first,
                        candidate.second - previous.second
                    ) < spacing
                })
                candidate
            }
            offsets.add(offset)
            val longitude = cluster.center.longitude + offset.first * 360.0 / worldSize
            val mercatorY = centerMercatorY - offset.second * 2.0 * PI / worldSize
            val latitude = (2.0 * atan(exp(mercatorY)) - PI / 2.0) * 180.0 / PI

            SpiderfyNode(
                review = mapReview,
                initialLocation = cluster.center,
                targetLocation = ReviewLocation(
                    latitude = latitude,
                    longitude = ((longitude + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                )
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

    /** Reduce el radio a la mitad por cada nivel de acercamiento respecto al zoom base. */
    private fun clusterRadiusForZoom(zoom: Double): Double =
        CLUSTER_BASE_RADIUS_DEGREES * 2.0.pow(CLUSTER_BASE_ZOOM - zoom)

    /** Actualiza el zoom, reagrupa las reseñas y cierra el despliegue cuya agrupación cambió. */
    fun onZoomChanged(newZoom: Double) {
        if (!newZoom.isFinite() || newZoom == _state.value.cameraZoom) return
        _state.update { it.copy(cameraZoom = newZoom) }
        refreshVisibleReviews()
    }

    companion object {
        // Coordenada por defecto
        val BOGOTA = ReviewLocation(4.6097, -74.0817)

        // Conserva el radio original al mostrar Bogotá con su zoom inicial.
        const val CLUSTER_BASE_ZOOM = 10.0
        const val CLUSTER_BASE_RADIUS_DEGREES = 0.015

        // En el spiderfy se usan círculos de 42 dp sin punta; sus bordes quedan juntos.
        private val SPIDERFY_MARKER_SPACING = 42.dp
        // Reserva espacio alrededor del marcador original, que conserva su punta.
        private val SPIDERFY_MINIMUM_RADIUS = 60.dp
        private const val SPIDERFY_CIRCLE_LIMIT = 8
        private const val SPIDERFY_ANGLE_STEP = 0.05
        private const val MAP_TILE_SIZE = 512.0
        private const val MERCATOR_MAX_LATITUDE = 85.0511287798066
    }
}
