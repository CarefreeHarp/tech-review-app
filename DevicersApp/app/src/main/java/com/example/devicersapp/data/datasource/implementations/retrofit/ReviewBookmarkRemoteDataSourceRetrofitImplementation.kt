package com.example.devicersapp.data.datasource.implementations.retrofit

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.data.datasource.services.*
import com.example.devicersapp.data.dto.ResponseDTO.retrofit.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.retrofit.*
import com.example.devicersapp.ui.models.*
import javax.inject.Inject

/** Implementa reseñas guardadas con Express y convierte sus respuestas a los modelos comunes. */
class ReviewBookmarkRemoteDataSourceRetrofitImplementation @Inject constructor(
    private val service: ReviewBookmarkRetrofitService
) : ReviewBookmarkRemoteDataSource {

    override suspend fun getReviewBookmarks(userId: Int): List<ReviewBookmarkInfo> =
        service.getReviewBookmarks()
            .filter { it.user_id == userId }
            .map { it.toReviewBookmarkInfo() }

    override suspend fun toggleReviewBookmark(userId: Int, reviewId: Int): Boolean {
        // En caso de que no haya endpoint configurado en Express/Retrofit aún:
        throw UnsupportedOperationException("El guardado de reseñas opera exclusivamente con Firestore.")
    }
}