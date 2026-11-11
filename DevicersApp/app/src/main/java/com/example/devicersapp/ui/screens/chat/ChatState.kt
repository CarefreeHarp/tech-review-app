package com.example.devicersapp.ui.screens.chat

import com.example.devicersapp.ui.models.ChatInfo
import com.example.devicersapp.ui.models.ChatMessageContent
import com.example.devicersapp.ui.models.UserSummary
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/** Datos y operaciones observables de la conversación; el scroll es estado interno de presentación. */
data class ChatState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val chat: ChatInfo? = null,
    val participant: UserSummary? = null,
    val currentUserId: Int? = null,
    val messages: List<ChatMessageContent> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingOlder: Boolean = false,
    val hasOlderMessages: Boolean = false,
    val inputText: String = "",
    val selectedPhotoUri: String? = null,
    val isSending: Boolean = false,
    val pendingLikeKeys: Set<String> = emptySet(),
    val error: Int? = null
)
