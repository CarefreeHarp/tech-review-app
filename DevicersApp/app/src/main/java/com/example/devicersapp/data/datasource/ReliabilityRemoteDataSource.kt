package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.ReviewReliabilityInfo
import com.example.devicersapp.ui.models.UserReliabilityInfo

/** Lee la confiabilidad que calcula la Cloud Function; la app nunca la escribe. */
interface ReliabilityRemoteDataSource {
    /** Confiabilidad del usuario, o nula si todavía no se ha calculado. */
    suspend fun getUserReliability(userId: Int): UserReliabilityInfo?

    /** Confiabilidad de una reseña, o nula si todavía no se ha calculado. */
    suspend fun getReviewReliability(reviewId: Int): ReviewReliabilityInfo?
}
