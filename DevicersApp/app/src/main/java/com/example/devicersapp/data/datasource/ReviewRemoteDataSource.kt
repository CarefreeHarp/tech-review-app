package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant

/** Operaciones de reseñas; devuelve modelos comunes y propaga los errores de la fuente seleccionada. */
interface ReviewRemoteDataSource {
    suspend fun getReviews(): List<ReviewInfo>

    /** Consulta diez reseñas anteriores al cursor con orden cronológico estable. */
    suspend fun getReviewPage(userId: Int?, cursor: ReviewCursor?): List<ReviewInfo> {
        val records = if (userId == null) getReviews() else getReviewsByUser(userId)
        return records.sortedWith(compareByDescending<ReviewInfo> { Instant.parse(it.createdAt) }.thenByDescending { it.id })
            .filter {
                cursor == null || Instant.parse(it.createdAt) < Instant.parse(cursor.createdAt) ||
                    (Instant.parse(it.createdAt) == Instant.parse(cursor.createdAt) && it.id < cursor.id)
            }.take(10)
    }

    /** Cuenta reseñas activas sin depender del tamaño de una página. */
    suspend fun countActiveReviewsByUser(userId: Int): Int = getReviewsByUser(userId).count { it.isActive }

    /** Calcula el promedio global de un producto, independientemente de la página visible. */
    suspend fun getAverageRatingByProduct(productId: Int): Double? = getReviewsByProduct(productId)
        .filter { it.isActive }
        .map { it.rating }
        .average()
        .takeIf { it.isFinite() }

    /** Une por fecha las páginas de los autores seleccionados. */
    suspend fun getReviewsPageByUsers(userIds: Set<Int>, cursor: ReviewCursor?): List<ReviewInfo> =
        getReviewsByUsers(userIds)
            .sortedWith(compareByDescending<ReviewInfo> { Instant.parse(it.createdAt) }.thenByDescending { it.id })
            .filter {
                cursor == null || Instant.parse(it.createdAt) < Instant.parse(cursor.createdAt) ||
                    (Instant.parse(it.createdAt) == Instant.parse(cursor.createdAt) && it.id < cursor.id)
            }.take(10)

    /** Consulta las reseñas recientes para el mapa desde la fuente configurada. */
    suspend fun getRecentMapReviews(since: Instant): List<MapReview> =
        throw UnsupportedOperationException("El mapa solo está disponible con Firestore.")

    /** Emite reseñas de los autores seleccionados; los transportes sin escucha entregan una lectura. */
    fun listenReviews(userIds: Set<Int>? = null): Flow<List<ReviewInfo>> = flow {
        emit(if (userIds == null) getReviews() else getReviewsByUsers(userIds))
    }

    /** Observa solo las reseñas más recientes de las cuentas seguidas. */
    fun listenRecentReviews(userIds: Set<Int>): Flow<List<ReviewInfo>> = flow {
        emit(getReviewsByUsers(userIds).sortedByDescending { it.createdAt }.take(10))
    }

    suspend fun getReviewById(reviewId: Int): ReviewInfo
    suspend fun getReviewsByUser(userId: Int): List<ReviewInfo>

    /** Consulta únicamente autores seleccionados; cada transporte puede agrupar los IDs. */
    suspend fun getReviewsByUsers(userIds: Set<Int>): List<ReviewInfo> = userIds.flatMap { getReviewsByUser(it) }
    suspend fun getReviewsByProduct(productId: Int): List<ReviewInfo>
    suspend fun createReview(draft: ReviewDraft): ReviewInfo
    suspend fun updateReview(
        reviewId: Int,
        changes: ReviewChanges
    ): ReviewInfo

    suspend fun deleteReview(reviewId: Int)
}
