package com.example.devicersapp.data.dto.RequestDTO.firestore

import com.example.devicersapp.ui.models.ChatMessageDraft
import com.example.devicersapp.ui.models.ChatMessageType
import com.google.firebase.firestore.FieldValue

/** Inicializa ambos contadores sin duplicar mensajes ni generar una marca de lectura ficticia. */
data class CreateChatFirestoreDto(
    val id: String,
    val firstUserId: Int,
    val secondUserId: Int
) {
    fun fields(): Map<String, Any?> = mapOf(
        "id" to id,
        "first_user_id" to firstUserId,
        "second_user_id" to secondUserId,
        "next_message_id_a" to 1,
        "next_message_id_b" to 1,
        "last_message_at" to null,
        "last_message_sender_id" to null,
        "messages_last_seen_at_a" to null,
        "messages_last_seen_at_b" to null
    )
}

/** Emite los campos del tipo elegido; una imagen puede incluir texto como descripción opcional. */
data class CreateChatMessageFirestoreDto(val draft: ChatMessageDraft) {
    fun fields(id: Int): Map<String, Any> = buildMap {
        put(
            "message_id",
            id
        )
        put(
            "type",
            draft.type.value
        )
        put(
            "sent_at",
            FieldValue.serverTimestamp()
        )
        put(
            "is_liked",
            false
        )
        when (draft.type) {
            ChatMessageType.TEXT -> put(
                "text",
                requireNotNull(draft.text).trim().also { require(it.isNotEmpty()) })

            ChatMessageType.IMAGE -> {
                put(
                    "image_storage_path",
                    requireNotNull(draft.imageStoragePath).also { require(it.isNotBlank()) })
                draft.text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    put(
                        "text",
                        it
                    )
                }
            }

            ChatMessageType.REVIEW -> put(
                "review_id",
                requireNotNull(draft.reviewId).also { require(it > 0) })
        }
    }
}
