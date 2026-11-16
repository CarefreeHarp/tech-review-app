package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.ChatRemoteDataSource
import com.example.devicersapp.data.dto.RequestDTO.firestore.CreateChatFirestoreDto
import com.example.devicersapp.data.dto.RequestDTO.firestore.CreateChatMessageFirestoreDto
import com.example.devicersapp.data.dto.ResponseDTO.firestore.*
import com.example.devicersapp.ui.models.*
import com.google.firebase.firestore.*
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

/**
 * Persistencia de conversaciones con subcolecciones numéricas por remitente.
 * Los listeners esperan confirmación del servidor para no interpretar caché incompleta como ausencia
 * de mensajes, ni fechas de escrituras pendientes como mensajes ya leídos.
 */
class ChatRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : ChatRemoteDataSource {
    private val chats get() = firestore.collection("chats")

    override fun listenChats(userId: Int): Flow<List<ChatInfo>> = callbackFlow {
        val query = chats.where(
            Filter.or(
                Filter.equalTo(
                    "first_user_id",
                    userId
                ),
                Filter.equalTo(
                    "second_user_id",
                    userId
                )
            )
        )
        val listener = query.addSnapshotListener(MetadataChanges.INCLUDE) {
            snapshot,
            error ->
            if (error != null) close(error)
            else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                runCatching { snapshot.documents.map { it.toChatFirestoreDto().toChatInfo() } }
                    .onSuccess { trySend(it) }.onFailure { close(it) }
            }
        }
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    override fun listenChat(
        chatId: String,
        userId: Int
    ): Flow<ChatInfo> = callbackFlow {
        val listener = chats.document(chatId).addSnapshotListener(MetadataChanges.INCLUDE) {
            snapshot,
            error ->
            if (error != null) close(error)
            else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                runCatching {
                    snapshot.toChatFirestoreDto().toChatInfo().also {
                        requireParticipant(
                            it,
                            userId
                        )
                    }
                }
                    .onSuccess { trySend(it) }.onFailure { close(it) }
            }
        }
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    /** Observa ambas orientaciones sin crear documentos al abrir una conversación desde el perfil. */
    override fun listenConversation(
        userId: Int,
        participantId: Int
    ): Flow<ChatInfo?> = callbackFlow {
        require(userId > 0 && participantId > 0 && userId != participantId)
        val query = chats.whereIn(
            FieldPath.documentId(),
            listOf(
                "${userId}_$participantId",
                "${participantId}_$userId"
            )
        )
        val listener = query.addSnapshotListener(MetadataChanges.INCLUDE) {
            snapshot,
            error ->
            if (error != null) close(error)
            else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                runCatching { snapshot.documents.firstOrNull()?.toChatFirestoreDto()?.toChatInfo() }
                    .onSuccess { trySend(it) }.onFailure { close(it) }
            }
        }
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    /**
     * El chat solo nace junto con su primer mensaje. Se leen ambas orientaciones antes de escribir:
     * dos primeros envíos simultáneos deben terminar en el mismo documento, sin mensajes perdidos.
     */
    override suspend fun sendFirstMessage(
        userId: Int,
        participantId: Int,
        draft: ChatMessageDraft
    ): String {
        require(userId > 0 && participantId > 0 && userId != participantId)
        val forward = chats.document("${userId}_$participantId")
        val reverse = chats.document("${participantId}_$userId")
        return firestore.runTransaction { transaction ->
            val first = transaction.get(forward)
            val second = transaction.get(reverse)
            val participant = transaction.get(firestore.collection("users").document(participantId.toString()))
            check(participant.exists() && participant.getBoolean("is_active") == true)
            val existing = if (first.exists()) first else if (second.exists()) second else null
            val reference = existing?.reference ?: forward
            val chat = existing?.toChatFirestoreDto()?.toChatInfo()
                ?: ChatInfo(
                    reference.id,
                    userId,
                    participantId,
                    null,
                    null,
                    null,
                    null
                )
            writeMessage(
                transaction,
                reference,
                existing,
                chat,
                userId,
                draft
            )
            reference.id
        }.await()
    }

    /**
     * El contador y sent_at se asignan en la misma transacción sobre el chat: los IDs mayores tienen
     * fechas de confirmación posteriores. Consultar el entero evita un índice compuesto distinto
     * por cada subcolección numérica de usuario. La mezcla entre autores sí compara sent_at completo.
     */
    private fun messages(
        chatId: String,
        senderId: Int
    ): Query = chats.document(chatId)
        .collection(senderId.toString()).orderBy(
            "message_id",
            Query.Direction.DESCENDING
        )

    override fun listenRecentMessages(
        chatId: String,
        senderId: Int
    ): Flow<List<ChatMessageInfo>> = callbackFlow {
        val listener = messages(
            chatId,
            senderId
        ).limit(PAGE_SIZE).addSnapshotListener(MetadataChanges.INCLUDE) {
            snapshot,
            error ->
            if (error != null) close(error)
            else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                runCatching { snapshot.documents.map { it.toChatMessageFirestoreDto().toChatMessageInfo(senderId) } }
                    .onSuccess { trySend(it) }.onFailure { close(it) }
            }
        }
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    /**
     * Cursor por contador confirmado; nunca usa offsets ni presupone que no existen huecos.
     * Source.SERVER evita interpretar una página incompleta de caché como el final del historial.
     * Si el servidor no está disponible, se propaga el error para permitir reintentar la página.
     */
    override suspend fun getMessagesPage(
        chatId: String,
        senderId: Int,
        cursor: ChatMessageCursor
    ): ChatMessagePage {
        val result = messages(
            chatId,
            senderId
        ).startAfter(cursor.messageId)
            .limit(PAGE_SIZE).get(Source.SERVER).await()
        val records = result.documents.map { it.toChatMessageFirestoreDto().toChatMessageInfo(senderId) }
        return ChatMessagePage(
            records,
            records.lastOrNull()?.let { ChatMessageCursor(it.id) },
            records.size == PAGE_SIZE.toInt()
        )
    }

    /**
     * El contador leído y el documento nuevo se confirman juntos. Un conflicto reejecuta este bloque;
     * por eso no incluye cargas de Storage, modificaciones de UI ni acciones externas a Firestore.
     */
    override suspend fun sendMessage(
        chatId: String,
        senderId: Int,
        draft: ChatMessageDraft
    ) {
        val reference = chats.document(chatId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(reference)
            val chat = snapshot.toChatFirestoreDto().toChatInfo()
            writeMessage(
                transaction,
                reference,
                snapshot,
                chat,
                senderId,
                draft
            )
        }.await()
    }

    /** Comparte la misma asignación de ID para mensajes posteriores y para el primer envío. */
    private fun writeMessage(
        transaction: Transaction,
        reference: DocumentReference,
        snapshot: DocumentSnapshot?,
        chat: ChatInfo,
        senderId: Int,
        draft: ChatMessageDraft
    ) {
        requireParticipant(
            chat,
            senderId
        )
        check(chat.deletedAccount == null) { "La conversación está cerrada." }
        val counter = if (senderId == chat.firstUserId) "next_message_id_a" else "next_message_id_b"
        val id = snapshot?.integer(counter) ?: 1
        check(id > 0 && id < Int.MAX_VALUE)
        val message = reference.collection(senderId.toString()).document(id.toString())
        check(!transaction.get(message).exists()) { "El contador apunta a un mensaje existente." }
        val fields = CreateChatMessageFirestoreDto(draft).fields(id)
        val summary = mapOf(
            counter to id + 1,
            "last_message_at" to FieldValue.serverTimestamp(),
            "last_message_sender_id" to senderId
        )
        transaction.set(
            message,
            fields
        )
        if (snapshot == null) {
            transaction.set(
                reference,
                CreateChatFirestoreDto(
                    chat.id,
                    chat.firstUserId,
                    chat.secondUserId
                ).fields() + summary
            )
        } else transaction.update(
            reference,
            summary
        )
    }

    /**
     * Consulta solo el último mensaje del otro remitente cuando el resumen pertenece a uno propio.
     * Source.SERVER exige una respuesta del servidor para no calcular los pendientes con una caché
     * desactualizada. A diferencia de get() sin fuente explícita, no recurre a la caché si falla la
     * conexión: propaga el error en lugar de presentar una comprobación antigua como vigente.
     */
    override suspend fun getLatestMessageAt(
        chatId: String,
        senderId: Int
    ): Instant? =
        messages(
            chatId,
            senderId
        ).limit(1).get(Source.SERVER).await().documents.firstOrNull()
            ?.getTimestamp("sent_at")?.toChatInstant()

    /** Solo el destinatario cambia el like. Repetir un doble toque confirma true, nunca lo alterna. */
    override suspend fun setMessageLiked(
        chatId: String,
        userId: Int,
        senderId: Int,
        messageId: Int,
        isLiked: Boolean
    ) {
        val reference = chats.document(chatId)
        val message = reference.collection(senderId.toString()).document(messageId.toString())
        firestore.runTransaction { transaction ->
            val chat = transaction.get(reference).toChatFirestoreDto().toChatInfo()
            requireParticipant(
                chat,
                userId
            )
            check(chat.deletedAccount == null) { "La conversación está cerrada." }
            check(senderId == chat.otherUserId(userId))
            val snapshot = transaction.get(message)
            check(snapshot.exists())
            transaction.update(
                message,
                "is_liked",
                isLiked
            )
        }.await()
    }

    /**
     * Avanza hasta la fecha confirmada del mensaje realmente visible, nunca hasta la hora de apertura.
     * Conserva la marca máxima cuando dos dispositivos del mismo usuario leen en distinto orden.
     */
    override suspend fun markMessagesSeen(
        chatId: String,
        userId: Int,
        through: Instant
    ) {
        val reference = chats.document(chatId)
        firestore.runTransaction { transaction ->
            val chat = transaction.get(reference).toChatFirestoreDto().toChatInfo()
            requireParticipant(
                chat,
                userId
            )
            // Los chats con una cuenta eliminada conservan el historial sin modificarlo.
            if (chat.deletedAccount != null) return@runTransaction
            val previous = chat.lastSeenAt(userId)
            if (previous == null || through > previous) {
                val field = if (userId == chat.firstUserId) "messages_last_seen_at_a" else "messages_last_seen_at_b"
                transaction.update(
                    reference,
                    field,
                    through.toChatTimestamp()
                )
            }
        }.await()
    }

    private fun requireParticipant(
        chat: ChatInfo,
        userId: Int
    ) {
        require(userId == chat.firstUserId || userId == chat.secondUserId)
    }

    private companion object {
        const val PAGE_SIZE = 20L
    }
}
