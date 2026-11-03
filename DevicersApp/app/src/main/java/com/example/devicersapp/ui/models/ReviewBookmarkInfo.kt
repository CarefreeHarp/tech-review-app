package com.example.devicersapp.ui.models

/** Guardado identificado por usuario y reseña, conservando su fecha original. */
data class ReviewBookmarkInfo(
    val userId: Int,
    val reviewId: Int,
    val createdAt: String?
)
