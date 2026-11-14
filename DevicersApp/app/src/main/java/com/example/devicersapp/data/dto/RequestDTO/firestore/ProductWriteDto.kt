package com.example.devicersapp.data.dto.RequestDTO.firestore

import com.example.devicersapp.ui.models.ProductDraft
import com.google.firebase.firestore.FieldValue

/**
 * Artículo documental del catálogo. Los campos que la aplicación no edita (especificaciones y
 * contador de tiendas) se crean con el mismo valor que usan los datos semilla.
 */
data class ProductFirestoreWriteDto(
    val category_id: Int,
    val category_name: String,
    val brand_name: String,
    val name: String,
    val model: String?,
    val description: String?,
    val image_url: String?,
    val release_date: String?
) {
    /** Documento completo de un artículo nuevo; la transacción asigna el ID numérico. */
    fun fields(id: Int): Map<String, Any?> = mapOf(
        "id" to id,
        "category_id" to category_id,
        "category_name" to category_name,
        "brand_name" to brand_name,
        "name" to name,
        "model" to model,
        "description" to description,
        "image_url" to image_url,
        "release_date" to release_date,
        "specifications" to "{}",
        "stores_count" to 0,
        "is_active" to true,
        "created_at" to FieldValue.serverTimestamp(),
        "updated_at" to FieldValue.serverTimestamp()
    )

    /** Solo los campos editables: conserva el ID, las tiendas, el estado y la fecha de creación. */
    fun updateFields(): Map<String, Any?> = mapOf(
        "category_id" to category_id,
        "category_name" to category_name,
        "brand_name" to brand_name,
        "name" to name,
        "model" to model,
        "description" to description,
        "image_url" to image_url,
        "release_date" to release_date,
        "updated_at" to FieldValue.serverTimestamp()
    )
}

/** Copia el borrador sin transformar sus valores. */
fun ProductDraft.toProductFirestoreWriteDto() = ProductFirestoreWriteDto(
    categoryId,
    categoryName,
    brandName,
    name,
    model,
    description,
    imageUrl,
    releaseDate
)
