package com.example.devicersapp.ui.screens.chats

import com.example.devicersapp.ui.models.ChatSummary
import com.example.devicersapp.ui.models.UserNoteInfo

/**
 * Estado completo de la lista de conversaciones; vacío solo se presenta después de una carga exitosa.
 *
 * @param ownNote Nota vigente del usuario; nula si no tiene.
 * @param ownProfileImageUrl Foto del usuario para su burbuja de nota.
 * @param friendNotes Notas vigentes de sus amigos mutuos.
 * @param noteEditorOpen Indica si está abierto el diálogo para escribir la nota.
 * @param noteDraft Texto que se escribe en el diálogo.
 * @param noteSaving Indica que la nota se está guardando o borrando.
 * @param noteError Aviso si no se pudo guardar o borrar la nota.
 */
data class ChatsState(
    val chats: List<ChatSummary> = emptyList(),
    val isLoading: Boolean = true,
    // Recarga pedida al deslizar: la lista actual sigue visible mientras se reabre la escucha.
    val isRefreshing: Boolean = false,
    val ownNote: UserNoteInfo? = null,
    val ownProfileImageUrl: String? = null,
    val friendNotes: List<UserNoteInfo> = emptyList(),
    val noteEditorOpen: Boolean = false,
    val noteDraft: String = "",
    val noteSaving: Boolean = false,
    val noteError: Int? = null,
    val error: Int? = null
)
