package com.example.devicersapp.ui.models

/**
 * Representa una reseña del feed construida con datos del backend.
 *
 * A diferencia de [ReviewContent], los textos llegan como cadenas de la API en lugar de recursos locales.
 *
 * @param reviewId Identificador de la reseña en el backend.
 * @param productId Identificador del artículo reseñado.
 * @param productName Nombre del artículo.
 * @param productBrand Nombre de la marca del artículo.
 * @param productCategory Nombre de la categoría del artículo.
 * @param productImage Imagen del artículo: nombre de un drawable local o URL remota.
 * @param productAverage Promedio de las calificaciones activas del artículo.
 * @param authorId Identificador del autor de la reseña.
 * @param authorUsername Nombre de usuario del autor, sin el prefijo `@`.
 * @param authorImage URL de la foto del autor obtenida desde la fuente seleccionada.
 * @param rating Calificación entera que el autor otorgó al artículo.
 * @param title Título opcional de la reseña.
 * @param body Cuerpo de la reseña.
 * @param likes Cantidad de likes recibidos.
 * @param comments Cantidad de comentarios activos publicados en la reseña.
 * @param createdAtMillis Momento de publicación en milisegundos desde la época Unix.
 * @param isLiked Indica si el usuario autenticado ya dio like a la reseña.
 * @param authorIsVerified Indica si el autor verificó su correo, para mostrar la palomita en su foto.
 * @param authorIsBirthday Indica si hoy es el cumpleaños del autor, para mostrar la torta en su foto.
 */
data class FeedReviewContent(
    val reviewId: Int,
    val productId: Int,
    val productName: String,
    val productBrand: String,
    val productCategory: String,
    val productImage: String?,
    val productAverage: Float,
    val authorId: Int?,
    val authorUsername: String?,
    val authorImage: String?,
    val rating: Int,
    val title: String?,
    val body: String,
    val likes: Int,
    val comments: Int,
    val createdAtMillis: Long,
    val isBookmarked: Boolean = false,
    val isLiked: Boolean = false,
    val authorIsVerified: Boolean = false,
    val authorIsBirthday: Boolean = false,
    val hideLikeCounts: Boolean = false
) {
    init {
        require(rating in 0..5) { "La calificación debe estar entre 0 y 5." }
    }
}
