package com.example.devicersapp.ui.models

/**
 * Comentario al que el usuario responde desde el compositor de una reseña.
 *
 * @param commentId ID del comentario que recibirá la respuesta.
 * @param authorName Nombre de usuario del autor del comentario, sin el prefijo `@`.
 */
data class ReplyTarget(
    val commentId: Int,
    val authorName: String,
)
