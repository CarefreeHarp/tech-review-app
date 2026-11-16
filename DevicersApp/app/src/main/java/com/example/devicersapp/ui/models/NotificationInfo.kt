package com.example.devicersapp.ui.models

/** Notificación persistida; conserva el tipo original y las referencias opcionales. */
data class NotificationInfo(
    val id: String,
    val userId: Int,
    val actorUserId: Int,
    val type: String,
    val reviewId: Int?,
    val commentId: Int?,
    val isRead: Boolean,
    val createdAt: String
)

/** Valores persistidos en el campo `type` de una notificación. */
object NotificationTypes {
    const val REVIEW_LIKE = "review_like"
    const val REVIEW_DISLIKE = "review_dislike"
    const val COMMENT_LIKE = "comment_like"
    const val COMMENT = "comment"
    // Aviso al autor de un comentario cuando alguien le responde.
    const val COMMENT_REPLY = "comment_reply"
    const val SUPERLIKE_PURCHASE = "superlike_purchase"
    const val FOLLOW = "follow"
    const val FOLLOW_REQUEST = "follow_request"
    const val FOLLOW_REQUEST_ACCEPTED = "follow_request_accepted"
}
