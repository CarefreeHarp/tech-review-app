package com.example.devicersapp.data.dto.ResponseDTO.firestore

import com.example.devicersapp.ui.models.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant

/** Representa el documento del chat sin arrastrar el SDK a los modelos comunes. */
data class ChatFirestoreDto(
    val id: String,
    val firstUserId: Int,
    val secondUserId: Int,
    val lastMessageAt: Timestamp?,
    val lastMessageSenderId: Int?,
    val lastSeenAtA: Timestamp?,
    val lastSeenAtB: Timestamp?,
    val deletedAccount: Int? = null
)

/** Representa exclusivamente los campos persistidos del mensaje; el autor pertenece a la ruta. */
data class ChatMessageFirestoreDto(
    val messageId: Int,
    val type: String,
    val sentAt: Timestamp,
    val isLiked: Boolean,
    val text: String?,
    val imageStoragePath: String?,
    val reviewId: Int?
)

/** Convierte sin pasar por milisegundos: dos mensajes pueden diferir dentro del mismo milisegundo. */
internal fun Timestamp.toChatInstant(): Instant = Instant.ofEpochSecond(
    seconds,
    nanoseconds.toLong()
)

internal fun Instant.toChatTimestamp(): Timestamp = Timestamp(
    epochSecond,
    nano
)

internal fun DocumentSnapshot.toChatFirestoreDto(): ChatFirestoreDto {
    val fields = checkNotNull(data)
    return ChatFirestoreDto(
        id = id,
        firstUserId = fields.integer("first_user_id"),
        secondUserId = fields.integer("second_user_id"),
        lastMessageAt = fields.getTimestamp("last_message_at"),
        lastMessageSenderId = fields.optionalInteger("last_message_sender_id"),
        lastSeenAtA = fields.getTimestamp("messages_last_seen_at_a"),
        lastSeenAtB = fields.getTimestamp("messages_last_seen_at_b"),
        deletedAccount = fields.optionalInteger("deletedAccount")
    )
}

fun ChatFirestoreDto.toChatInfo() = ChatInfo(
    id,
    firstUserId,
    secondUserId,
    lastMessageAt?.toChatInstant(),
    lastMessageSenderId,
    lastSeenAtA?.toChatInstant(),
    lastSeenAtB?.toChatInstant(),
    deletedAccount
)

internal fun DocumentSnapshot.toChatMessageFirestoreDto(): ChatMessageFirestoreDto {
    val fields = checkNotNull(data)
    val messageId = fields.integer("message_id")
    check(messageId > 0 && id == messageId.toString())
    return ChatMessageFirestoreDto(
        messageId,
        fields.text("type"),
        checkNotNull(fields.getTimestamp("sent_at")),
        fields.flag("is_liked"),
        fields.getString("text"),
        fields.getString("image_storage_path"),
        fields.optionalInteger("review_id")
    )
}

fun ChatMessageFirestoreDto.toChatMessageInfo(senderId: Int) = ChatMessageInfo(
    messageId,
    senderId,
    ChatMessageType.entries.first { it.value == type },
    sentAt.toChatInstant(),
    isLiked,
    text,
    imageStoragePath,
    reviewId
)
