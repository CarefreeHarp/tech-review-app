package com.example.devicersapp.ui.models

/**
 * Datos de reseña independientes del contrato JSON del backend.
 *
 * @param isLiked Indica si el usuario autenticado ya dio like; solo se calcula cuando el repositorio recibe su ID.
 */
data class ReviewInfo(
    val id: Int,
    val userId: Int?,
    val articleId: Int,
    val rating: Int,
    val title: String?,
    val body: String,
    val isActive: Boolean,
    val createdAt: String,
    val updatedAt: String,
    val user: UserInfo? = null,
    val article: ProductInfo? = null,
    val likes: Int? = null,
    val commentsCount: Int = 0,
    val comments: List<ReplyContent>? = null,
    val isLiked: Boolean = false,
    val location: ReviewLocation? = null,
    val hideLikeCounts: Boolean = false
)

/** Posición estable de una reseña en el orden cronológico descendente. */
data class ReviewCursor(
    val createdAt: String,
    val id: Int
)
