package com.example.devicersapp.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.location.LocationProvider
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.ReviewLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.devicersapp.ui.models.ReviewCluster
import com.example.devicersapp.ui.models.SpiderfyNode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Coordina todo lo que la pantalla necesita saber, pero no dibuja el mapa por sí mismo.
 * Pide las reseñas al repositorio y guarda el resultado en MapState. La pantalla observa ese
 * estado para saber qué mostrar: una carga, un error, una lista vacía o las reseñas recibidas.
 * También pide la ubicación del teléfono cuando hay que centrar el mapa y decide qué hacer si
 * no está disponible. El mapa recibe esa decisión y mueve la cámara hacia el lugar indicado.
 */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val reviews: ReviewRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {
    // Aquí se guardan los datos de la pantalla. Solo este ViewModel puede modificarlos;
    // la vista observa la versión de lectura llamada state y se actualiza cuando cambia.
    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state.asStateFlow()

    init {
        // Al entrar, se piden las reseñas una vez. Si aparece una nueva mientras el mapa sigue
        // abierto, no se añade automáticamente: hay que salir y volver a entrar para recargar.
        viewModelScope.launch {
            // El repositorio calcula el límite de 24 horas y el DataSource consulta Firestore.
            // Cuando llegan aquí, ya se descartaron las reseñas inactivas o sin ubicación.
            val result = reviews.getRecentMapReviews()
            if (result.isSuccess) {
                val recentReviews = result.getOrThrow()
                val (clusters, individuals) = computeClusters(recentReviews)
                _state.update {
                    it.copy(
                        reviews = recentReviews,
                        clusters = clusters, // <- NUEVO
                        individualReviews = individuals, // <- NUEVO
                        geoJson = generateGeoJson(recentReviews), // <- NUEVO
                        loading = false
                    )
                }
            } else {
                // Si falla, la pantalla muestra un mensaje de error.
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
     * Si ya se preguntó durante esta instancia de la pantalla, no vuelve a pedirlo. Si el permiso
     * ya estaba concedido, busca la ubicación y devuelve false porque no hace falta preguntar.
     * Si todavía falta el permiso, devuelve true para que la vista muestre la pregunta de Android.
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
     * Recibe la respuesta a la pregunta de Android: si se aceptó, busca la posición actual;
     * si se rechazó, muestra Bogotá para que el mapa siga siendo útil sin permiso.
     */
    fun onPermissionResult(granted: Boolean) {
        _state.update { it.copy(permissionDenied = !granted) }
        if (granted) centerMap() else centerOnBogota()
    }

    /**
     * Pide una ubicación nueva al abrir el mapa con permiso o al pulsar «Centrar mapa».
     * Si no hay permiso o no se obtiene un punto, usa Bogotá. El número de zoom indica qué
     * tanto se acerca el mapa: 14 para la posición y 10 para ver una zona amplia de Bogotá.
     * cameraRequest aumenta en cada intento para que el mapa vuelva a centrarse incluso si
     * el destino es el mismo, por ejemplo después de que el usuario haya movido el mapa.
     */
    fun centerMap() {
        viewModelScope.launch {
            // Obtener este punto para mirar el mapa no lo guarda en ninguna reseña ni en Firestore.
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

    private companion object {
        val BOGOTA = ReviewLocation(
            4.6097,
            -74.0817
        )
    }

    //Funcion que convierte la lista de MapReview a un FeatureCollection de GeoJSON, se llama la funcion cuando lleguen los datos del repo
    /** Convierte la lista de reseñas al formato que MapTiler exige para clústeres y heatmaps. */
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
     * Agrupa reseñas cercanas en clústeres basados en distancia aproximada en coordenadas.
     */
    private fun computeClusters(
        reviews: List<MapReview>,
        thresholdDegrees: Double = 0.015 // ~350-400 metros (0.0035)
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
     * Calcula la posición en espiral de Arquímedes para las reseñas de un clúster seleccionado.
     */
    fun onClusterClicked(cluster: ReviewCluster) {
        if (_state.value.activeClusterId == cluster.id) {
            // Si pulsa el mismo clúster activo, se colapsa la espiral
            dismissSpiderfy()
            return
        }

        val count = cluster.reviews.size
        val angleSeparation = 0.75 // Radianes de paso
        val baseRadius = 0.00065  // Radio base en grados
        val radiusStep = 0.00015  // Incremento por cada nodo

        val nodes = cluster.reviews.mapIndexed { index, mapReview ->
            val angle = index * angleSeparation
            val radius = baseRadius + (index * radiusStep)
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

    /**
     * Oculta el despliegue en espiral.
     */
    fun dismissSpiderfy() {
        _state.update {
            it.copy(
                activeClusterId = null,
                spiderfyNodes = emptyList()
            )
        }
    }

    /**
     * Actualiza el zoom actual para determinar la visibilidad del heatmap vs marcadores.
     */
    fun onZoomChanged(newZoom: Double) {
        _state.update { it.copy(cameraZoom = newZoom) }
    }
}
