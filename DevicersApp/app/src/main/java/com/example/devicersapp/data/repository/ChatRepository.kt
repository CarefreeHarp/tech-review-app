package com.example.devicersapp.data.repository

import android.net.Uri
import com.example.devicersapp.data.datasource.ChatRemoteDataSource
import com.example.devicersapp.data.datasource.StorageRemoteDataSource
import com.example.devicersapp.ui.models.*
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

/** Coordina conversaciones, perfiles y contenido compartido sin exponer el SDK a presentación. */
@Singleton
class ChatRepository @Inject constructor(
    private val source: ChatRemoteDataSource,
    private val users: UserRepository,
    private val reviews: ReviewRepository,
    private val products: ProductRepository,
    private val storage: StorageRemoteDataSource
) {
    fun listenChats(userId: Int) = source.listenChats(userId).map { chats ->
        val participants = users.getByIds(chats.filter { it.deletedAccount == null }.map { it.otherUserId(userId) }.toSet())
        chats.filter { it.lastMessageAt != null }
            .sortedWith(compareByDescending<ChatInfo> { it.lastMessageAt }.thenBy { it.id }).mapNotNull { chat ->
            (if (chat.deletedAccount != null) UserSummary(
                id = chat.otherUserId(userId),
                username = "",
                biography = null,
                profileImageUrl = null
            ) else participants[chat.otherUserId(userId)]?.toUserSummary())?.let { participant ->
                val latestReceived = if (chat.lastMessageSenderId == participant.id) chat.lastMessageAt
                else source.getLatestMessageAt(
                    chat.id,
                    participant.id
                )
                val seen = chat.lastSeenAt(userId)
                ChatSummary(
                    chat,
                    participant,
                    hasUnreadMessages = latestReceived != null && (seen == null || latestReceived > seen)
                )
            }
        }
    }

    fun listenChat(
        chatId: String,
        userId: Int
    ) = source.listenChat(
        chatId,
        userId
    )

    fun listenRecentMessages(
        chatId: String,
        senderId: Int
    ) = source.listenRecentMessages(
        chatId,
        senderId
    )

    suspend fun getMessagesPage(
        chatId: String,
        senderId: Int,
        cursor: ChatMessageCursor
    ) = source.getMessagesPage(
        chatId,
        senderId,
        cursor
    )

    fun listenConversation(
        userId: Int,
        participantId: Int
    ) = source.listenConversation(
        userId,
        participantId
    )

    suspend fun sendFirstMessage(
        userId: Int,
        participantId: Int,
        draft: ChatMessageDraft
    ) = source.sendFirstMessage(
        userId,
        participantId,
        draft
    )

    suspend fun sendMessage(
        chatId: String,
        senderId: Int,
        draft: ChatMessageDraft
    ) = source.sendMessage(
        chatId,
        senderId,
        draft
    )

    suspend fun setMessageLiked(
        chatId: String,
        userId: Int,
        message: ChatMessageInfo,
        isLiked: Boolean
    ) =
        source.setMessageLiked(
            chatId,
            userId,
            message.senderId,
            message.id,
            isLiked
        )

    suspend fun markMessagesSeen(
        chatId: String,
        userId: Int,
        through: Instant
    ) = source.markMessagesSeen(
        chatId,
        userId,
        through
    )

    /** Ruta única independiente del contador: Storage se completa antes de entrar a la transacción. */
    suspend fun uploadPhoto(
        senderId: Int,
        uri: Uri
    ): String {
        // La ruta no depende de un documento que aún no existe al preparar el primer mensaje.
        val path = "chatPhotos/$senderId/${UUID.randomUUID()}"
        storage.uploadImage(
            path,
            uri
        )
        return path
    }

    suspend fun getPhotoUrl(path: String): String = storage.getImageUrl(path)

    /** Solo consulta la reseña compartida, su autor y su producto, sin descargar comentarios. */
    suspend fun getSharedReview(reviewId: Int): SharedReviewInfo? {
        return try {
            val review = reviews.getReviewById(reviewId).getOrThrow()
            if (!review.isActive) return null
            val author = review.userId?.let { users.getById(it) }
            val product = products.getProductById(review.articleId).getOrThrow()
            if (author?.isActive == false || !product.isActive) return null
            SharedReviewInfo(
                review.id,
                author?.toUserSummary(),
                product.name,
                review.rating,
                review.title
            )
        } catch (error: NoSuchElementException) {
            // Una referencia retirada sigue siendo un mensaje válido, con tarjeta no disponible.
            null
        }
    }
}
