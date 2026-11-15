package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.ReviewDislikeStatus

/** Dislikes de reseñas; como los likes, se guardan en una subcolección de la reseña. */
interface ReviewDislikeRemoteDataSource {
    /** Devuelve si el usuario dio dislike a la reseña y cuántos dislikes tiene. */
    suspend fun getDislikeStatus(reviewId: Int, userId: Int): ReviewDislikeStatus

    /** Da dislike si el usuario aún no lo había dado o lo quita si ya existía, notificando al autor de la reseña. */
    suspend fun sendReviewDislike(
        reviewId: Int,
        userId: Int
    ): ReviewDislikeStatus
}
