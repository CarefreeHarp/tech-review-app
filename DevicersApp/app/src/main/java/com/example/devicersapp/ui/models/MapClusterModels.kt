package com.example.devicersapp.ui.models

/**
 * Representa un grupo de reseñas ubicadas en un radio cercano en el mapa.
 */
data class ReviewCluster(
    val id: String,
    val center: ReviewLocation,
    val reviews: List<MapReview>
)

/**
 * Representa una reseña desplegada individualmente alrededor de un clúster en espiral.
 */
data class SpiderfyNode(
    val review: MapReview,
    val initialLocation: ReviewLocation,
    val targetLocation: ReviewLocation
)