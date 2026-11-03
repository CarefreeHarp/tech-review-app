package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Contrato de chats exclusivo de Firestore; sus consumidores no conocen snapshots ni referencias SDK. */
interface ChatRemoteDataSource {
    fun listenChats(userId: Int): Flow<List<ChatInfo>>
    fun listenChat(
        chatId: String,
        userId: Int
    ): Flow<ChatInfo>

    fun listenConversation(
        userId: Int,
        participantId: Int
    ): Flow<ChatInfo?>

    suspend fun sendFirstMessage(
        userId: Int,
        participantId: Int,
        draft: ChatMessageDraft
    ): String

    suspend fun getLatestMessageAt(
        chatId: String,
        senderId: Int
    ): Instant?

    fun listenRecentMessages(
        chatId: String,
        senderId: Int
    ): Flow<List<ChatMessageInfo>>

    suspend fun getMessagesPage(
        chatId: String,
        senderId: Int,
        cursor: ChatMessageCursor
    ): ChatMessagePage

    suspend fun sendMessage(
        chatId: String,
        senderId: Int,
        draft: ChatMessageDraft
    )

    suspend fun setMessageLiked(
        chatId: String,
        userId: Int,
        senderId: Int,
        messageId: Int,
        isLiked: Boolean
    )

    suspend fun markMessagesSeen(
        chatId: String,
        userId: Int,
        through: Instant
    )
}
