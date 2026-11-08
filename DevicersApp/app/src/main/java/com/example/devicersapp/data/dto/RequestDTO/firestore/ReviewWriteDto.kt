package com.example.devicersapp.data.dto.RequestDTO.firestore

import com.example.devicersapp.ui.models.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.GeoPoint

/** Reseña plana; guarda referencias y opcionalmente categoría desnormalizada. */
data class CreateReviewFirestoreDto(
    val user_id: Int,
    val article_id: Int,
    val rating: Int,
    val title: String?,
    val body: String,
    val location: ReviewLocation? = null,
    val category_id: Int? = null,
    val category_name: String? = null
) {
    fun fields(id: Int): Map<String, Any?> = buildMap {
        putAll(mapOf(
            "id" to id,
            "user_id" to user_id,
            "article_id" to article_id,
            "rating" to rating,
            "title" to title,
            "body" to body,
            "likes_count" to 0,
            "comments_count" to 0,
            "is_active" to true,
            "created_at" to FieldValue.serverTimestamp(),
            "updated_at" to FieldValue.serverTimestamp()
        ))
        category_id?.let { put("category_id", it) }
        category_name?.let { put("category_name", it) }
        location?.let {
            put(
                "location",
                GeoPoint(
                    it.latitude,
                    it.longitude
                )
            )
        }
    }
}

/** Convierte el borrador sin copiar los datos del artículo dentro de la reseña. */
fun ReviewDraft.toCreateReviewFirestoreDto() = CreateReviewFirestoreDto(
    userId,
    articleId,
    rating,
    title,
    body,
    location
)

/** Campos editables de una reseña; null significa conservar el valor existente. */
data class UpdateReviewFirestoreDto(
    val rating: Int?,
    val title: String?,
    val body: String?,
    val is_active: Boolean?,
    val user_id: Int?,
    val article_id: Int?,
    val category_id: Int? = null,
    val category_name: String? = null
) {
    fun fields(): Map<String, Any> = buildMap {
        rating?.let { put("rating", it) }
        title?.let { put("title", it) }
        body?.let { put("body", it) }
        is_active?.let { put("is_active", it) }
        user_id?.let { put("user_id", it) }
        article_id?.let { put("article_id", it) }
        category_id?.let { put("category_id", it) }
        category_name?.let { put("category_name", it) }
        put("updated_at", FieldValue.serverTimestamp())
    }
}

/** Mantiene los mismos campos editables que la implementación HTTP. */
fun ReviewChanges.toUpdateReviewFirestoreDto() = UpdateReviewFirestoreDto(
    rating,
    title,
    body,
    isActive,
    userId,
    articleId
)