package com.example.devicersapp.ui.screens.chats

import com.example.devicersapp.ui.models.ChatSummary

/** Estado completo de la lista de conversaciones; vacío solo se presenta después de una carga exitosa. */
data class ChatsState(
    val chats: List<ChatSummary> = emptyList(),
    val isLoading: Boolean = true,
    val error: Int? = null
)
