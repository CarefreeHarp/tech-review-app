package com.example.devicersapp.ui.screens.forgot_password

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.AuthRepository
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Valida el correo y solicita a Firebase el envío del enlace de recuperación de contraseña. */
@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordState())
    val uiState: StateFlow<ForgotPasswordState> = _uiState

    init {
        // El acceso envía el correo que ya estaba escrito para que no haya que digitarlo otra vez.
        _uiState.update { it.copy(email = savedStateHandle.get<String>("email").orEmpty()) }
    }

    /** Ajusta los márgenes como en acceso, conservando el correo y cualquier envío en curso. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                }
            )
        }
    }

    /** Actualiza el correo escrito y descarta el resultado del envío anterior. */
    fun onEmailChange(email: String) {
        _uiState.update {
            it.copy(
                email = email,
                isEmailSent = false,
                errorMessage = null,
                errorMessageResId = null
            )
        }
    }

    /** Valida el correo y, si es correcto, solicita el envío del enlace de recuperación. */
    fun onSendResetEmail() {
        val current = _uiState.value
        if (current.isSending) return

        val email = current.email.trim()
        val validationError = when {
            email.isEmpty() -> R.string.auth_error_email_required
            !email.matches(EMAIL_REGEX) -> R.string.register_validation_email
            else -> null
        }
        _uiState.update {
            it.copy(
                isEmailSent = false,
                errorMessage = null,
                errorMessageResId = validationError
            )
        }
        if (validationError != null) return

        _uiState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            val result = authRepository.sendPasswordResetEmail(email)
            _uiState.update { state ->
                state.copy(
                    isSending = false,
                    isEmailSent = result.isSuccess,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    private companion object {
        // Mismo formato que acepta el registro, para no rechazar correos que allí sí son válidos.
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
