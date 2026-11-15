package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.ReliabilityRemoteDataSource
import com.example.devicersapp.ui.models.ReliabilityLevel
import com.example.devicersapp.ui.models.ReviewReliabilityInfo
import com.example.devicersapp.ui.models.UserReliabilityInfo
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

/**
 * Lee los campos reliability_* que las Cloud Functions guardan en users/{userId} y el
 * reliability_score y reliability_level de reviews/{reviewId}. Se leen aparte para no cambiar los DTO compartidos.
 */
class ReliabilityRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : ReliabilityRemoteDataSource {

    override suspend fun getUserReliability(userId: Int): UserReliabilityInfo? {
        require(userId > 0)
        val user = firestore.collection("users").document(userId.toString()).get(Source.SERVER).await()
        val isAdmin = user.getBoolean("is_admin") == true
        val score = user.getLong("reliability_score") ?: if (isAdmin) 100L else return null
        return UserReliabilityInfo(
            score = if (isAdmin) 100 else score.toInt(),
            level = if (isAdmin) ReliabilityLevel.HIGH else ReliabilityLevel.fromStored(user.getString("reliability_level")),
            recency = (user.getLong("reliability_recency") ?: 0L).toInt(),
            seniority = (user.getLong("reliability_seniority") ?: 0L).toInt(),
            approval = (user.getLong("reliability_approval") ?: 0L).toInt()
        )
    }

    override suspend fun getReviewReliability(reviewId: Int): ReviewReliabilityInfo? {
        require(reviewId > 0)
        val review = firestore.collection("reviews").document(reviewId.toString()).get(Source.SERVER).await()
        val score = review.getLong("reliability_score") ?: return null
        return ReviewReliabilityInfo(
            score = score.toInt(),
            level = ReliabilityLevel.fromStored(review.getString("reliability_level"))
        )
    }
}
