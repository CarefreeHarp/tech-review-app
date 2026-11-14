package com.example.devicersapp.ui.models

/**
 * Datos editables de un producto del catálogo, que el administrador crea o modifica.
 *
 * @param releaseDate Fecha en el formato AAAA-MM-DD que usan los artículos guardados, o null si se desconoce.
 * @param imageUrl URL pública de la foto en Storage, o null si el producto no tiene foto.
 */
data class ProductDraft(
    val name: String,
    val brandName: String,
    val model: String?,
    val description: String?,
    val categoryId: Int,
    val categoryName: String,
    val releaseDate: String?,
    val imageUrl: String?
)
