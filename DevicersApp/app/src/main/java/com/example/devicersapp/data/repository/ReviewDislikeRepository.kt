package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.ReviewDislikeRemoteDataSource
import com.example.devicersapp.ui.models.ReviewDislikeStatus
import javax.inject.Inject

/** Dislikes de reseñas; alimentan la aprobación con la que se calcula la confiabilidad del autor. */
class ReviewDislikeRepository @Inject constructor(
    private val source: ReviewDislikeRemoteDataSource
) {
    suspend fun getDislikeStatus(reviewId: Int, userId: Int): Result<ReviewDislikeStatus> =
        repositoryResult { source.getDislikeStatus(reviewId, userId) }

    /** Da o quita el dislike del usuario y entrega el estado confirmado. */
    suspend fun sendReviewDislike(
        reviewId: Int,
        userId: Int
    ): Result<ReviewDislikeStatus> =
        repositoryResult {
            source.sendReviewDislike(
                reviewId,
                userId
            )
        }
}
