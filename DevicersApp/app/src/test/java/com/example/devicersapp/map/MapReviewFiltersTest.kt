package com.example.devicersapp.map

import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.MapReviewFilters
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.models.ReviewLocation
import com.example.devicersapp.ui.models.applyMapFilters
import com.example.devicersapp.ui.models.mapCategoryOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Pruebas de los filtros del mapa: se aplican en memoria, así que no necesitan Firebase. */
class MapReviewFiltersTest {

    private val now = Instant.parse("2026-11-09T12:00:00Z")

    private fun mapReview(
        id: Int,
        hoursAgo: Long,
        rating: Int = 4,
        userId: Int = 10,
        categoryId: Int = 2,
        categoryName: String = "Celulares"
    ) = MapReview(
        review = ReviewInfo(
            id = id,
            userId = userId,
            articleId = 1,
            rating = rating,
            title = "Reseña $id",
            body = "Texto",
            isActive = true,
            createdAt = now.minusSeconds(hoursAgo * 3600).toString(),
            updatedAt = now.toString(),
            article = ProductInfo(
                id = 1, categoryId = categoryId, brandId = null, name = "", model = null,
                description = null, imageUrl = null, releaseDate = null, specifications = null,
                isActive = true, createdAt = "", updatedAt = "", categoryName = categoryName
            )
        ),
        location = ReviewLocation(4.6, -74.0)
    )

    private fun List<MapReview>.ids() = map { it.review.id }

    @Test
    fun defaultFilters_keepEveryReview() {
        val reviews = listOf(mapReview(1, 1), mapReview(2, 23, rating = 1))
        assertEquals(listOf(1, 2), reviews.applyMapFilters(MapReviewFilters(), emptySet(), now).ids())
        assertFalse(MapReviewFilters().isActive)
    }

    @Test
    fun recency_dropsReviewsOlderThanTheSelectedHours() {
        val reviews = listOf(mapReview(1, 1), mapReview(2, 5), mapReview(3, 12))
        val result = reviews.applyMapFilters(MapReviewFilters(maxAgeHours = 6), emptySet(), now)
        assertEquals(listOf(1, 2), result.ids())
    }

    @Test
    fun rating_keepsOnlyReviewsInsideTheRange() {
        val reviews = (1..5).map { mapReview(it, 1, rating = it) }
        val result = reviews.applyMapFilters(MapReviewFilters(minRating = 2, maxRating = 4), emptySet(), now)
        assertEquals(listOf(2, 3, 4), result.ids())
    }

    @Test
    fun category_allowsSeveralCategoriesAtOnce() {
        val reviews = listOf(
            mapReview(1, 1, categoryId = 2),
            mapReview(2, 1, categoryId = 4, categoryName = "Computadores"),
            mapReview(3, 1, categoryId = 5, categoryName = "Videojuegos")
        )
        val result = reviews.applyMapFilters(MapReviewFilters(categoryIds = setOf(2, 5)), emptySet(), now)
        assertEquals(listOf(1, 3), result.ids())
    }

    @Test
    fun following_keepsOnlyFollowedAuthors() {
        val reviews = listOf(mapReview(1, 1, userId = 10), mapReview(2, 1, userId = 20))
        val result = reviews.applyMapFilters(MapReviewFilters(onlyFollowing = true), setOf(20), now)
        assertEquals(listOf(2), result.ids())
    }

    @Test
    fun combinedFilters_mustAllMatch() {
        val reviews = listOf(
            mapReview(1, 1, rating = 5, userId = 20, categoryId = 2),
            mapReview(2, 1, rating = 2, userId = 20, categoryId = 2),
            mapReview(3, 10, rating = 5, userId = 20, categoryId = 2),
            mapReview(4, 1, rating = 5, userId = 30, categoryId = 2)
        )
        val filters = MapReviewFilters(maxAgeHours = 3, minRating = 4, categoryIds = setOf(2), onlyFollowing = true)
        assertEquals(listOf(1), reviews.applyMapFilters(filters, setOf(20), now).ids())
        assertTrue(filters.isActive)
    }

    @Test
    fun categoryOptions_areDistinctAndSortedByName() {
        val reviews = listOf(
            mapReview(1, 1, categoryId = 4, categoryName = "Computadores"),
            mapReview(2, 1, categoryId = 2, categoryName = "Celulares"),
            mapReview(3, 1, categoryId = 4, categoryName = "Computadores")
        )
        assertEquals(listOf("Celulares", "Computadores"), reviews.mapCategoryOptions().map { it.name })
    }
}
