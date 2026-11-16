package com.example.devicersapp.ui.models

import java.time.Instant

/** Conversación privada; A es quien la inició y B su destinatario. */
data class ChatInfo(
    val id: String,
    val firstUserId: Int,
    val secondUserId: Int,
    val lastMessageAt: Instant?,
    val lastMessageSenderId: Int?,
    val messagesLastSeenAtA: Instant?,
    val messagesLastSeenAtB: Instant?,
    val deletedAccount: Int? = null
) {
    fun otherUserId(userId: Int): Int = if (userId == firstUserId) secondUserId else firstUserId
    fun lastSeenAt(userId: Int): Instant? =
        if (userId == firstUserId) messagesLastSeenAtA else messagesLastSeenAtB
}

/** Identidad del destinatario y fecha necesarias para la lista y el selector de conversaciones. */
data class ChatSummary(
    val chat: ChatInfo,
    val participant: UserSummary,
    val lastMessageDate: String? = null,
    val hasUnreadMessages: Boolean = false
)

/** Proyección visual calculada por los ViewModels de lista y compartir, con zona del dispositivo. */
fun ChatSummary.withDisplayDate(): ChatSummary = copy(
    lastMessageDate = chat.lastMessageAt
        ?.atZone(java.time.ZoneId.systemDefault())
        ?.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
)

/** Tipos admitidos por el contrato documental; no se persisten ordinales del enum. */
enum class ChatMessageType(val value: String) { TEXT("text"), IMAGE("image"), REVIEW("review") }

/** Mensaje confirmado; el remitente viene de la ruta y la fecha conserva fracciones de segundo. */
data class ChatMessageInfo(
    val id: Int,
    val senderId: Int,
    val type: ChatMessageType,
    val sentAt: Instant,
    val isLiked: Boolean,
    val text: String? = null,
    val imageStoragePath: String? = null,
    val reviewId: Int? = null
) {
    val key: String get() = "${senderId}_$id"
}

/** Cursor numérico independiente por remitente, asignado junto con la fecha por la transacción. */
data class ChatMessageCursor(val messageId: Int)

/** Página de hasta veinte mensajes; el cursor no cambia cuando llega un mensaje nuevo. */
data class ChatMessagePage(
    val messages: List<ChatMessageInfo>,
    val cursor: ChatMessageCursor?,
    val hasMore: Boolean
)

/** Contenido a enviar. El DataSource valida qué campo corresponde al tipo elegido. */
data class ChatMessageDraft(
    val type: ChatMessageType,
    val text: String? = null,
    val imageStoragePath: String? = null,
    val reviewId: Int? = null
)

/** Datos mínimos de una reseña compartida; no incorpora comentarios ni descarga el catálogo. */
data class SharedReviewInfo(
    val id: Int,
    val author: UserSummary?,
    val productName: String,
    val rating: Int,
    val title: String?
)

/** Mensaje listo para pintar; las consultas de imagen y reseña ocurren fuera de Compose. */
data class ChatMessageContent(
    val message: ChatMessageInfo,
    val isOwn: Boolean,
    val timeLabel: String,
    val dayHeader: String? = null,
    val imageUrl: String? = null,
    val sharedReview: SharedReviewInfo? = null,
    val contentFailed: Boolean = false,
    val isSeenMarker: Boolean = false
)
