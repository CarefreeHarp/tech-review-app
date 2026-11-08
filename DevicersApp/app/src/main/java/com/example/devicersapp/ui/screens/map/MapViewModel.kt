package com.example.devicersapp.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.location.LocationProvider
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.ui.models.ReviewLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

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
                // Si la consulta funciona, la vista recibe la lista y deja de mostrar la carga.
                val recentReviews = result.getOrThrow()
                _state.update {
                    it.copy(
                        reviews = recentReviews,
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
}
