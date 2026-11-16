package com.example.devicersapp.ui.screens.chats

import com.example.devicersapp.ui.models.UserNoteInfo
import com.example.devicersapp.ui.models.withDisplayDate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.NoteRepository
import com.example.devicersapp.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Escucha únicamente las conversaciones del perfil autenticado mientras la lista está visible.
 * También carga las notas de sus amigos mutuos y permite publicar, cambiar o borrar la propia.
 */
@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val chats: ChatRepository,
    private val users: UserRepository,
    private val notes: NoteRepository
) : ViewModel() {
    private val state = MutableStateFlow(ChatsState())
    val uiState = state.asStateFlow()
    private var loadJob: Job? = null

    fun onResume() {
        if (loadJob?.isActive == true) return
        listenChats(refreshing = false)
    }

    /**
     * Recarga al deslizar: reabre la escucha de chats (que ya se actualiza sola, pero puede haber
     * fallado) y vuelve a consultar las notas, que solo se leen una vez por entrada a la pantalla.
     */
    fun onRefresh() {
        val current = state.value
        if (current.isLoading || current.isRefreshing) return
        loadJob?.cancel()
        loadNotes()
        listenChats(refreshing = true)
    }

    /** Abre la escucha de chats; en una recarga conserva la lista visible hasta la primera respuesta. */
    private fun listenChats(refreshing: Boolean) {
        state.update {
            it.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                error = null
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val userId = users.getAuthenticatedUser().id
                chats.listenChats(userId).collect { records ->
                    // copy conserva las notas, que se cargan aparte.
                    state.update {
                        it.copy(
                            chats = records.map { record -> record.withDisplayDate() },
                            isLoading = false,
                            isRefreshing = false,
                            error = null
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = R.string.chat_load_error
                    )
                }
            }
        }
    }

    fun onStop() {
        loadJob?.cancel()
        // Una recarga interrumpida al salir no debe dejar el indicador girando al volver.
        state.update { it.copy(isRefreshing = false) }
    }

    /**
     * Carga la nota propia y las de los amigos mutuos. Si falla, la lista de chats sigue
     * funcionando y la fila de notas simplemente no muestra las de los amigos.
     */
    fun loadNotes() {
        viewModelScope.launch {
            try {
                val user = users.getAuthenticatedUser()
                state.update { it.copy(ownProfileImageUrl = user.profileImageUrl) }
                val own = notes.getOwnNote(user.id)
                val friends = notes.getFriendNotes(user.id)
                state.update { it.copy(ownNote = own, friendNotes = friends) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update { it.copy(friendNotes = emptyList()) }
            }
        }
    }

    /** Abre el diálogo con la nota actual para poder editarla. */
    fun openNoteEditor() {
        state.update {
            it.copy(
                noteEditorOpen = true,
                noteDraft = it.ownNote?.text.orEmpty(),
                noteError = null
            )
        }
    }

    /** Actualiza el texto del diálogo sin pasar del máximo permitido. */
    fun onNoteDraftChange(text: String) {
        state.update { it.copy(noteDraft = text.take(UserNoteInfo.MAX_LENGTH)) }
    }

    /** Cierra el diálogo sin guardar. */
    fun dismissNoteEditor() {
        if (state.value.noteSaving) return
        state.update { it.copy(noteEditorOpen = false, noteError = null) }
    }

    /** Publica el texto del diálogo; vacío equivale a borrar la nota. */
    fun saveNote() = updateNote { userId -> notes.saveNote(userId, state.value.noteDraft) }

    /** Borra la nota del usuario. */
    fun deleteNote() = updateNote { userId -> notes.deleteNote(userId) }

    private fun updateNote(operation: suspend (Int) -> Result<Unit>) {
        if (state.value.noteSaving) return
        state.update { it.copy(noteSaving = true, noteError = null) }
        viewModelScope.launch {
            val result = try {
                operation(users.getAuthenticatedUser().id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (result.isSuccess) {
                state.update { it.copy(noteSaving = false, noteEditorOpen = false) }
                loadNotes()
            } else {
                state.update { it.copy(noteSaving = false, noteError = R.string.note_save_error) }
            }
        }
    }
}
