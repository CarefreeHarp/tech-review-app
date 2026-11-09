package com.example.devicersapp.ui.models

/**
 * Reseña seleccionada en el mapa con los datos mínimos que muestra su panel.
 * El producto y el autor se consultan al tocar el marcador, porque la consulta del mapa no los trae.
 *
 * @param mapReview Reseña y ubicación del marcador tocado.
 * @param productName Nombre del producto; nulo mientras se consulta o si no se pudo obtener.
 * @param authorName Nombre de usuario del autor; nulo mientras se consulta o si no se pudo obtener.
 * @param loading Indica que todavía se están consultando el producto y el autor.
 */
data class MapReviewPreview(
    val mapReview: MapReview,
    val productName: String? = null,
    val authorName: String? = null,
    val loading: Boolean = true
)
