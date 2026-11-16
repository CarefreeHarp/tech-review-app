package com.example.devicersapp.data.dto.ResponseDTO.firestore

import com.example.devicersapp.ui.models.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.GeoPoint

/** Campos de reseñas en Firestore v9; incluye campos desnormalizados opcionales de categoría. */
data class ReviewFirestoreDto(
    val id: Int,
    val user_id: Int?,
    val article_id: Int,
    val rating: Int,
    val title: String?,
    val body: String,
    val likes_count: Int,
    val comments_count: Int,
    val is_active: Boolean,
    val created_at: Timestamp?,
    val updated_at: Timestamp?,
    val location: GeoPoint? = null,
    val category_id: Int? = null,
    val category_name: String? = null
)

/** Decodifica el documento sin consultas implícitas a otras colecciones. */
internal fun DocumentSnapshot.toReviewFirestoreDto(): ReviewFirestoreDto {
    check(integer("id") == numericDocumentId())
    return checkNotNull(data).toReviewFirestoreDto()
}

internal fun Map<String, Any?>.toReviewFirestoreDto(): ReviewFirestoreDto = ReviewFirestoreDto(
    id = integer("id"),
    user_id = optionalInteger("user_id"),
    article_id = integer("article_id"),
    rating = integer("rating"),
    title = getString("title"),
    body = text("body"),
    likes_count = integer("likes_count"),
    comments_count = integer("comments_count"),
    is_active = flag("is_active"),
    created_at = getTimestamp("created_at"),
    updated_at = getTimestamp("updated_at"),
    location = get("location") as? GeoPoint,
    category_id = (get("category_id") as? Number)?.toInt(),
    category_name = getString("category_name")
)

/** Traduce el transporte al modelo común conservando campos y referencias. */
fun ReviewFirestoreDto.toReviewInfo(): ReviewInfo = ReviewInfo(
    id = id,
    userId = user_id,
    articleId = article_id,
    rating = rating,
    title = title,
    body = body,
    likes = likes_count,
    commentsCount = comments_count,
    isActive = is_active,
    createdAt = checkNotNull(created_at.isoText()) { "Fecha created_at ausente" },
    updatedAt = checkNotNull(updated_at.isoText()) { "Fecha updated_at ausente" },
    location = location?.let {
        ReviewLocation(
            latitude = it.latitude,
            longitude = it.longitude
        )
    },
    article = if (category_id != null) {
        ProductInfo(
            id = article_id,
            categoryId = category_id,
            brandId = null,
            name = "",
            model = null,
            description = null,
            imageUrl = null,
            releaseDate = null,
            specifications = null,
            isActive = true,
            createdAt = "",
            updatedAt = "",
            categoryName = category_name ?: ""
        )
    } else null
)