package com.example.devicersapp.ui.screens.chats

import com.example.devicersapp.ui.models.withDisplayDate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Escucha únicamente las conversaciones del perfil autenticado mientras la lista está visible. */
@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val chats: ChatRepository,
    private val users: UserRepository
) : ViewModel() {
    private val state = MutableStateFlow(ChatsState())
    val uiState = state.asStateFlow()
    private var loadJob: Job? = null

    fun onResume() {
        if (loadJob?.isActive == true) return
        state.update {
            it.copy(
                isLoading = true,
                error = null
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val userId = users.getAuthenticatedUser().id
                chats.listenChats(userId).collect { records ->
                    state.update {
                        ChatsState(
                            chats = records.map { it.withDisplayDate() },
                            isLoading = false
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.update {
                    it.copy(
                        isLoading = false,
                        error = R.string.chat_load_error
                    )
                }
            }
        }
    }

    fun onStop() {
        loadJob?.cancel()
    }
}
