package com.example.devicersapp.ui.models

/** Estado confirmado del like de un comentario y su conteo persistido. */
data class CommentLikeStatus(
    val isLiked: Boolean,
    val likes: Int
)
