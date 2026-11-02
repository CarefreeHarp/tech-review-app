package com.example.devicersapp.ui.models

/** Estado del selector inferior, incluido en el estado de Home o Review; no mantiene una sesión. */
data class ReviewShareState(
    val reviewId: Int? = null,
    val chats: List<ChatSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val sentChatId: String? = null,
    val error: Int? = null
)
