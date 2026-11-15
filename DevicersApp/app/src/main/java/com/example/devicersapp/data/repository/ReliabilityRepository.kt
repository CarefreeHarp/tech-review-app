package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.ReliabilityRemoteDataSource
import com.example.devicersapp.ui.models.ReviewReliabilityInfo
import com.example.devicersapp.ui.models.UserReliabilityInfo
import javax.inject.Inject

/** Confiabilidad de usuarios y reseñas; la calculan las Cloud Functions y la app solo la muestra. */
class ReliabilityRepository @Inject constructor(
    private val source: ReliabilityRemoteDataSource
) {
    suspend fun getUserReliability(userId: Int): Result<UserReliabilityInfo?> =
        repositoryResult { source.getUserReliability(userId) }

    suspend fun getReviewReliability(reviewId: Int): Result<ReviewReliabilityInfo?> =
        repositoryResult { source.getReviewReliability(reviewId) }
}
