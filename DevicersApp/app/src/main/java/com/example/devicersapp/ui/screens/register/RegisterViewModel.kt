package com.example.devicersapp.ui.screens.register

import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.repository.AuthRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.utils.Utils
import com.example.devicersapp.ui.models.UserDraft
import com.example.devicersapp.ui.utils.birthday.birthDateDigits
import com.example.devicersapp.ui.utils.birthday.birthDateDigitsToIso
import com.example.devicersapp.ui.utils.birthday.validateBirthDate
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Gestiona la validación y las acciones de presentación del registro. */
@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val users: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterState())
    val uiState: StateFlow<RegisterState> = _uiState

    /** Ajusta el ancho como en acceso sin descartar campos ni resultados de validación. */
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

    /** Actualiza el nombre que la persona escribe en el formulario. */
    fun onUsernameChange(username: String) {
        _uiState.update {
            it.copy(
                username = username,
                isUsernameValid = username.isNotBlank()
            )
        }
    }

    /** Actualiza el correo y vuelve a calcular las validaciones relacionadas. */
    fun onEmailChange(email: String) {
        _uiState.update { state -> state.withValidation(email = email) }
    }

    /** Actualiza y valida la fecha seleccionada en el calendario. */
    fun onBirthDateChange(birthDate: String) {
        val digits = birthDateDigits(birthDate)
        _uiState.update { state ->
            state.withValidation(birthDate = digits).copy(
                birthDateDisplay = if (digits.length == 8) {
                    "${digits.substring(0, 2)} / ${digits.substring(2, 4)} / ${digits.substring(4)}"
                } else "",
                showBirthDatePicker = false
            )
        }
    }

    /** Controla la visibilidad del calendario de nacimiento. */
    fun setBirthDatePickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showBirthDatePicker = visible) }
    }

    /** Actualiza la contraseña y vuelve a calcular las validaciones relacionadas. */
    fun onPasswordChange(password: String) {
        _uiState.update { state -> state.withValidation(password = password) }
    }

    /** Actualiza la confirmación de contraseña y vuelve a calcular su coincidencia. */
    fun onConfirmationPasswordChange(confirmationPassword: String) {
        _uiState.update { state -> state.withValidation(confirmationPassword = confirmationPassword) }
    }

    /** Alterna la visibilidad compartida de los dos campos de contraseña. */
    fun onPasswordVisibilityChange() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    /** Valida el formulario y registra la cuenta antes de notificar el éxito a la vista. */
    fun onCreateAccount(onRegistrationSuccess: () -> Unit) {
        var isRegistrationValid = false

        _uiState.update { state ->
            val validatedState = state.withValidation()
            isRegistrationValid = validatedState.isUsernameValid && validatedState.isEmailValid &&
                validatedState.isPasswordValid &&
                validatedState.isConfirmationPasswordValid &&
                validatedState.birthDateError == null
            validatedState.copy(
                showValidationWarning = true,
                registrationErrorMessage = null
            )
        }
        if (!isRegistrationValid) return

        viewModelScope.launch {
            if (signUp()) {
                onRegistrationSuccess()
            }
        }
    }

    /** Registra una cuenta y refleja en el estado el error contenido en el resultado. */
    suspend fun signUp(): Boolean {
        val signUpResult = authRepository.signUp(
            email = _uiState.value.email,
            password = _uiState.value.password
        )
        if (signUpResult.isFailure) {
            updateRegistrationError(signUpResult.exceptionOrNull())
            return false
        }

        return try {
            val account = checkNotNull(Utils.getCurrentUser())
            users.createIfMissing(
                UserDraft(
                    Utils.getCurrentUserId(),
                    account.email.orEmpty(),
                    _uiState.value.username.trim(),
                    account.photoUrl?.toString(),
                    birthDate = birthDateDigitsToIso(_uiState.value.birthDate)
                )
            )
            // Asocia este dispositivo a la cuenta nueva para recibir notificaciones push; el registro no depende de ello.
            users.registerFcmToken()
            // El correo de verificación tampoco bloquea el registro: puede reenviarse desde el perfil propio.
            authRepository.sendEmailVerification()
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            updateRegistrationError(error)
            false
        }
    }

    /** Publica un error de autenticación recibido desde el repositorio. */
    private fun updateRegistrationError(exception: Throwable?) {
        _uiState.update { state ->
            state.copy(registrationErrorMessage = exception?.message.orEmpty())
        }
    }

    /** Construye un estado consistente sin duplicar las reglas de validación. */
    private fun RegisterState.withValidation(
        email: String = this.email,
        birthDate: String = this.birthDate,
        password: String = this.password,
        confirmationPassword: String = this.confirmationPassword
    ): RegisterState {
        val emailIsValid = email.matches(EMAIL_REGEX)
        val passwordIsValid = password.matches(PASSWORD_REGEX)

        return copy(
            // Se valida antes de crear Auth para no dejar cuentas sin un perfil válido.
            isUsernameValid = username.isNotBlank(),
            email = email,
            birthDate = birthDate,
            password = password,
            confirmationPassword = confirmationPassword,
            isEmailValid = emailIsValid,
            isPasswordValid = passwordIsValid,
            isConfirmationPasswordValid = confirmationPassword.isNotEmpty() &&
                password == confirmationPassword,
            // La fecha es opcional: el campo vacío no produce error.
            birthDateError = validateBirthDate(birthDate, LocalDate.now())
        )
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        val PASSWORD_REGEX = Regex("^(?=(?:.*\\d){3,}).{6,}$")
    }
}
