package com.example.devicersapp.ui.models

import java.time.Duration
import java.time.Instant

/**
 * Filtros que la persona aplica sobre las reseñas del mapa. Se aplican en memoria sobre las reseñas
 * ya consultadas, así que cambiarlos no genera nuevas lecturas en Firestore.
 *
 * @param maxAgeHours Antigüedad máxima de la reseña, entre 1 y 24 horas.
 * @param minRating Calificación mínima incluida, de 1 a 5.
 * @param maxRating Calificación máxima incluida, de 1 a 5.
 * @param categoryIds Categorías seleccionadas; vacío significa todas.
 * @param onlyFollowing Muestra solo reseñas de las personas que sigue el usuario.
 */
data class MapReviewFilters(
    val maxAgeHours: Int = MAX_AGE_HOURS,
    val minRating: Int = MIN_RATING,
    val maxRating: Int = MAX_RATING,
    val categoryIds: Set<Int> = emptySet(),
    val onlyFollowing: Boolean = false
) {
    /** Indica si hay algún filtro distinto del valor por defecto, para resaltar el botón. */
    val isActive: Boolean get() = this != MapReviewFilters()

    companion object {
        const val MAX_AGE_HOURS = 24
        const val MIN_RATING = 1
        const val MAX_RATING = 5
    }
}

/**
 * Categoría que se ofrece como opción de filtro, tomada de las reseñas presentes en el mapa.
 *
 * @param id Identificador de la categoría.
 * @param name Nombre que se muestra en el chip.
 */
data class MapCategoryOption(
    val id: Int,
    val name: String
)

/**
 * Devuelve solo las reseñas que cumplen todos los filtros a la vez.
 *
 * @param filters Filtros seleccionados por la persona.
 * @param followedUserIds Autores que sigue el usuario; solo se usa con [MapReviewFilters.onlyFollowing].
 * @param now Momento de referencia para calcular la antigüedad; se recibe para poder probarlo.
 */
fun List<MapReview>.applyMapFilters(
    filters: MapReviewFilters,
    followedUserIds: Set<Int>,
    now: Instant = Instant.now()
): List<MapReview> {
    val oldestAllowed = now.minus(Duration.ofHours(filters.maxAgeHours.toLong()))
    return filter { mapReview ->
        val review = mapReview.review
        val createdAt = runCatching { Instant.parse(review.createdAt) }.getOrNull()
        val recentEnough = createdAt != null && !createdAt.isBefore(oldestAllowed)
        val ratingInRange = review.rating in filters.minRating..filters.maxRating
        val categoryMatches = filters.categoryIds.isEmpty() ||
            review.article?.categoryId in filters.categoryIds
        val authorMatches = !filters.onlyFollowing || review.userId in followedUserIds
        recentEnough && ratingInRange && categoryMatches && authorMatches
    }
}

/** Reúne las categorías distintas de las reseñas del mapa, ordenadas por nombre. */
fun List<MapReview>.mapCategoryOptions(): List<MapCategoryOption> =
    mapNotNull { mapReview ->
        mapReview.review.article
            ?.takeIf { it.categoryName.isNotBlank() }
            ?.let { MapCategoryOption(id = it.categoryId, name = it.categoryName) }
    }
        .distinctBy { it.id }
        .sortedBy { it.name }
