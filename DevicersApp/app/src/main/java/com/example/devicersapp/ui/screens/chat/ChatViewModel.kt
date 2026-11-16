package com.example.devicersapp.ui.screens.chat

import android.net.Uri
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Mantiene las dos secuencias del chat, mezcla páginas y publica una única lista descendente.
 * Las estructuras privadas son buffers de paginación; únicamente uiState determina la interfaz.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chats: ChatRepository,
    private val users: UserRepository
) : ViewModel() {
    private val state = MutableStateFlow(ChatState())
    val uiState = state.asStateFlow()
    private var loadJob: Job? = null
    private val pagingMutex = Mutex()
    private var requestedChatId: String? = null
    private var requestedParticipantId: Int? = null
    private val buffers = mutableMapOf<Int, MutableMap<String, ChatMessageInfo>>()
    private val cursors = mutableMapOf<Int, ChatMessageCursor?>()
    private val exhausted = mutableMapOf<Int, Boolean>()
    private val highestReceivedIds = mutableMapOf<Int, Int>()
    private val displayedKeys = mutableSetOf<String>()
    private val photoUrls = mutableMapOf<String, String>()
    private val contentFailures = mutableSetOf<String>()
    private val sharedReviews = mutableMapOf<Int, SharedReviewInfo?>()
    private var uploadedPhoto: Pair<String, String>? = null
    private var lastSeenRequested: Instant? = null
    private var isVisible = false
    private var seenJob: Job? = null
    private var pendingSeenThrough: Instant? = null

    /** Ajusta únicamente el ancho del cuerpo de mensajes sin reiniciar la conversación. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        state.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = if (windowSize == AppWindowSize.Large) 0.6f else 1f
            )
        }
    }

    /** Reinicia las consultas al regresar, preservando el borrador de la misma conversación. */
    fun onResume(
        chatId: String?,
        participantId: Int? = null
    ) {
        isVisible = true
        val sameChat = requestedChatId == chatId && requestedParticipantId == participantId
        if (loadJob?.isActive == true && sameChat) return
        loadJob?.cancel()
        val previous = state.value
        requestedChatId = chatId
        requestedParticipantId = participantId
        state.update {
            ChatState(
                windowSize = it.windowSize,
                contentWidthFraction = it.contentWidthFraction,
                inputText = if (sameChat) previous.inputText else "",
                selectedPhotoUri = if (sameChat) previous.selectedPhotoUri else null,
                isSending = sameChat && previous.isSending
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val user = users.getAuthenticatedUser()
                val initial = if (chatId != null) chats.listenChat(
                    chatId,
                    user.id
                ).first() else {
                    val recipient = requireNotNull(participantId)
                    require(recipient > 0 && recipient != user.id)
                    val participant = users.getById(recipient).toUserSummary()
                    // Abrir la pantalla no crea documentos. Esta escucha también recibe el primer envío
                    // del otro usuario si ambos abrieron una conversación que todavía no existía.
                    state.update {
                        it.copy(
                            currentUserId = user.id,
                            participant = participant,
                            isLoading = false
                        )
                    }
                    chats.listenConversation(
                        user.id,
                        recipient
                    ).filterNotNull().first()
                }
                val participant = if (initial.deletedAccount != null) null else users.getById(initial.otherUserId(user.id)).toUserSummary()
                pagingMutex.withLock {
                    buffers.clear(); cursors.clear(); exhausted.clear(); highestReceivedIds.clear(); displayedKeys.clear()
                    photoUrls.clear(); sharedReviews.clear(); contentFailures.clear(); lastSeenRequested = null
                    state.update {
                        it.copy(
                            chat = initial,
                            currentUserId = user.id,
                            participant = participant
                        )
                    }
                }
                combine(
                    chats.listenChat(
                        initial.id,
                        user.id
                    ),
                    chats.listenRecentMessages(
                        initial.id,
                        initial.firstUserId
                    ),
                    chats.listenRecentMessages(
                        initial.id,
                        initial.secondUserId
                    )
                ) {
                    chat,
                    first,
                    second ->
                    Triple(
                        chat,
                        first,
                        second
                    )
                }
                    .collect { (chat, first, second) ->
                        pagingMutex.withLock {
                            val firstEmission = buffers.isEmpty()
                            state.update { it.copy(chat = chat) }
                            acceptRecent(
                                chat.firstUserId,
                                first,
                                firstEmission
                            )
                            acceptRecent(
                                chat.secondUserId,
                                second,
                                firstEmission
                            )
                            if (firstEmission) revealOlderMessages(20)
                            publishMessages()
                        }
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        isLoading = false,
                        isLoadingOlder = false,
                        error = R.string.chat_load_error
                    )
                }
            }
        }
    }

    fun onStop() {
        isVisible = false; pendingSeenThrough = null; loadJob?.cancel(); seenJob?.cancel()
    }

    /**
     * Una ventana limitada pierde documentos cuando entran nuevos: no los borramos del historial.
     * Solo los IDs posteriores al máximo conocido se incorporan como mensajes nuevos visibles.
     */
    private suspend fun acceptRecent(
        senderId: Int,
        messages: List<ChatMessageInfo>,
        firstEmission: Boolean
    ) {
        val buffer = buffers.getOrPut(senderId) { mutableMapOf() }
        val previousHighest = highestReceivedIds[senderId] ?: 0
        // Si llegan más de veinte mensajes durante una reconexión, la ventana no contiene todos.
        // Se recupera únicamente el hueco entre la ventana nueva y el máximo confirmado anterior.
        if (!firstEmission && messages.isNotEmpty() && messages.last().id > previousHighest + 1) {
            var gapCursor = ChatMessageCursor(messages.last().id)
            while (gapCursor.messageId > previousHighest + 1) {
                val chatId = state.value.chat?.id ?: break
                val page = chats.getMessagesPage(
                    chatId,
                    senderId,
                    gapCursor
                )
                page.messages.forEach { message ->
                    buffer[message.key] = message
                    if (message.id > previousHighest) displayedKeys.add(message.key)
                }
                val next = page.cursor ?: break
                if (next.messageId >= gapCursor.messageId) break
                gapCursor = next
                if (!page.hasMore) break
            }
        }
        messages.forEach { message ->
            buffer[message.key] = message
            if (!firstEmission && message.id > previousHighest) displayedKeys.add(message.key)
        }
        highestReceivedIds[senderId] = maxOf(
            previousHighest,
            messages.maxOfOrNull { it.id } ?: 0)
        if (firstEmission) {
            cursors[senderId] = messages.lastOrNull()?.let { ChatMessageCursor(it.id) }
            exhausted[senderId] = messages.size < 20
        }
    }

    fun loadOlderMessages() {
        if (state.value.isLoading || state.value.isLoadingOlder || !state.value.hasOlderMessages) return
        state.update {
            it.copy(
                isLoadingOlder = true,
                error = null
            )
        }
        viewModelScope.launch {
            try {
                pagingMutex.withLock { revealOlderMessages(20); publishMessages() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update { it.copy(error = R.string.chat_history_error) }
            } finally {
                state.update { it.copy(isLoadingOlder = false) }
            }
        }
    }

    /**
     * Mezcla por cabezas. Antes de elegir, repone cualquier secuencia agotada que aún tenga páginas:
     * así nunca muestra un mensaje antiguo de A omitiendo uno más reciente de B todavía no leído.
     * Se conservan los sobrantes, por lo que subir no siempre requiere otra consulta.
     */
    private suspend fun revealOlderMessages(count: Int) {
        val chat = state.value.chat ?: return
        val senders = listOf(
            chat.firstUserId,
            chat.secondUserId
        )
        repeat(count) {
            for (sender in senders) {
                if (buffers.getValue(sender).values.none { it.key !in displayedKeys } && exhausted[sender] != true) {
                    val cursor = cursors[sender]
                    if (cursor == null) exhausted[sender] = true else {
                        val page = chats.getMessagesPage(
                            chat.id,
                            sender,
                            cursor
                        )
                        page.messages.forEach { buffers.getValue(sender)[it.key] = it }
                        cursors[sender] = page.cursor ?: cursor
                        exhausted[sender] = !page.hasMore
                    }
                }
            }
            val next = senders.mapNotNull { sender ->
                buffers.getValue(sender).values.filter { it.key !in displayedKeys }.minWithOrNull(messageOrder(chat))
            }.minWithOrNull(messageOrder(chat)) ?: return
            displayedKeys.add(next.key)
        }
    }

    /** En orden descendente B precede a A en empate; la LazyColumn invertida deja A arriba de B. */
    private fun messageOrder(chat: ChatInfo): Comparator<ChatMessageInfo> =
        compareByDescending<ChatMessageInfo> { it.sentAt }
            .thenByDescending { if (it.senderId == chat.firstUserId) 0 else 1 }.thenByDescending { it.id }

    /** Resuelve adjuntos una vez por pantalla y produce etiquetas y separadores sin truncar el orden. */
    private suspend fun publishMessages() {
        val current = state.value
        val chat = current.chat ?: return
        val userId = current.currentUserId ?: return
        val messages =
            buffers.values.flatMap { it.values }.filter { it.key in displayedKeys }.sortedWith(messageOrder(chat))
        for (message in messages) {
            try {
                message.imageStoragePath?.let { path ->
                    if (path !in photoUrls) photoUrls[path] = chats.getPhotoUrl(path)
                }
                message.reviewId?.let { id ->
                    if (!sharedReviews.containsKey(id)) sharedReviews[id] = chats.getSharedReview(id)
                }
                contentFailures.remove(message.key)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Un adjunto inaccesible no impide leer o paginar el resto de la conversación.
                contentFailures.add(message.key)
            }
        }
        val zone = ZoneId.systemDefault()
        val dates = messages.map { it.sentAt.atZone(zone).toLocalDate() }
        val recipientSeen = chat.lastSeenAt(chat.otherUserId(userId))
        val seenKey =
            messages.firstOrNull { it.senderId == userId && recipientSeen != null && it.sentAt <= recipientSeen }?.key
        val contents = messages.mapIndexed {
            index,
            message ->
            val date = dates[index].format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            ChatMessageContent(
                message = message,
                isOwn = message.senderId == userId,
                timeLabel = message.sentAt.atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm")),
                dayHeader = if (index == messages.lastIndex || dates[index + 1] != dates[index]) date else null,
                imageUrl = message.imageStoragePath?.let(photoUrls::get),
                sharedReview = message.reviewId?.let(sharedReviews::get),
                contentFailed = message.key in contentFailures,
                isSeenMarker = message.key == seenKey
            )
        }
        val hasOlder =
            buffers.values.any { buffer -> buffer.keys.any { it !in displayedKeys } } || exhausted.values.any { !it }
        state.update {
            it.copy(
                messages = contents,
                isLoading = false,
                hasOlderMessages = hasOlder,
                // Los fallos de adjuntos se representan en su burbuja, sin un aviso global duplicado.
                error = null
            )
        }
    }

    /** Selecciona la operación que falló sin descartar el texto que aún no se ha enviado. */
    fun retry() {
        when (state.value.error) {
            R.string.chat_send_error -> sendMessage()
            R.string.chat_history_error -> loadOlderMessages()
            else -> {
                loadJob?.cancel()
                onResume(
                    requestedChatId,
                    requestedParticipantId
                )
            }
        }
    }

    fun onTextChange(text: String) {
        state.update { it.copy(inputText = text) }
    }

    fun onPhotoSelected(uri: Uri?) {
        if (state.value.isSending) return
        uploadedPhoto = null
        state.update {
            it.copy(
                selectedPhotoUri = uri?.toString(),
                error = null
            )
        }
    }

    /** Reutiliza el archivo ya subido si Firestore falla; limpiar el borrador solo confirma un envío exitoso. */
    fun sendMessage() {
        val current = state.value
        val participantId = current.participant?.id ?: return
        val userId = current.currentUserId ?: return
        if (current.chat?.deletedAccount != null || current.isSending || (current.inputText.isBlank() && current.selectedPhotoUri == null)) return
        state.update {
            it.copy(
                isSending = true,
                error = null
            )
        }
        viewModelScope.launch {
            try {
                val draft = current.selectedPhotoUri?.let { uri ->
                    val path = uploadedPhoto?.takeIf { it.first == uri }?.second
                        ?: chats.uploadPhoto(
                            userId,
                            Uri.parse(uri)
                        ).also { uploadedPhoto = uri to it }
                    ChatMessageDraft(
                        ChatMessageType.IMAGE,
                        text = current.inputText,
                        imageStoragePath = path
                    )
                } ?: ChatMessageDraft(
                    ChatMessageType.TEXT,
                    text = current.inputText
                )
                val chat = current.chat
                if (chat == null) chats.sendFirstMessage(
                    userId,
                    participantId,
                    draft
                )
                else chats.sendMessage(
                    chat.id,
                    userId,
                    draft
                )
                uploadedPhoto = null
                state.update {
                    it.copy(
                        isSending = false,
                        selectedPhotoUri = null,
                        inputText = ""
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        isSending = false,
                        error = R.string.chat_send_error
                    )
                }
            }
        }
    }

    /** El doble toque asigna true; tocar un corazón visible asigna false. No alterna por accidente. */
    fun setMessageLiked(
        key: String,
        isLiked: Boolean
    ) {
        val current = state.value
        val content = current.messages.firstOrNull { it.message.key == key } ?: return
        val chat = current.chat ?: return
        val userId = current.currentUserId ?: return
        if (chat.deletedAccount != null || content.isOwn || content.message.isLiked == isLiked || key in current.pendingLikeKeys) return
        state.update { it.copy(pendingLikeKeys = it.pendingLikeKeys + key) }
        viewModelScope.launch {
            try {
                chats.setMessageLiked(
                    chat.id,
                    userId,
                    content.message,
                    isLiked
                )
                pagingMutex.withLock {
                    buffers[content.message.senderId]?.set(
                        key,
                        content.message.copy(isLiked = isLiked)
                    )
                    publishMessages()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update { it.copy(error = R.string.chat_like_error) }
            } finally {
                state.update { it.copy(pendingLikeKeys = it.pendingLikeKeys - key) }
            }
        }
    }

    /** Recibe claves realmente visibles; una apertura o una página precargada no equivalen a lectura. */
    fun onMessagesVisible(keys: Set<String>) {
        if (!isVisible) return
        val current = state.value
        val chat = current.chat ?: return
        val userId = current.currentUserId ?: return
        val through =
            current.messages.filter { !it.isOwn && it.message.key in keys }.maxOfOrNull { it.message.sentAt } ?: return
        val previous = listOfNotNull(
            chat.lastSeenAt(userId),
            lastSeenRequested
        ).maxOrNull()
        if (previous != null && through <= previous) return
        pendingSeenThrough = listOfNotNull(
            pendingSeenThrough,
            through
        ).maxOrNull()
        if (seenJob?.isActive == true) return
        seenJob = viewModelScope.launch {
            try {
                // Si aparece otro mensaje visible durante la escritura, se confirma después sin perderlo.
                while (isVisible) {
                    val next = pendingSeenThrough ?: break
                    pendingSeenThrough = null
                    chats.markMessagesSeen(
                        chat.id,
                        userId,
                        next
                    )
                    lastSeenRequested = next
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                pendingSeenThrough = null
                state.update { it.copy(error = R.string.chat_seen_error) }
            }
        }
    }
}
