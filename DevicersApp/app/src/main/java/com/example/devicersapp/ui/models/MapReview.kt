package com.example.devicersapp.ui.models

/**
 * Reseña preparada para el mapa: siempre contiene el punto donde se dibujará.
 *
 * @param review Información completa de la reseña para su identificación y futuras consultas.
 * @param location Ubicación necesaria para mostrar la reseña en el mapa.
 */
data class MapReview(
    val review: ReviewInfo,
    val location: ReviewLocation
)
