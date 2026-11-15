package com.example.devicersapp.ui.screens.register

import com.example.devicersapp.ui.models.BirthDateError
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Representa el estado observable completo del formulario de registro.
 *
 * @param birthDate Dígitos DDMMAAAA de la fecha de nacimiento opcional; la pantalla dibuja los separadores.
 * @param birthDateError Motivo por el que no se admite la fecha, o `null` si está vacía o es válida.
 */
data class RegisterState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val username: String = "",
    val email: String = "",
    val birthDate: String = "",
    val birthDateDisplay: String = "",
    val showBirthDatePicker: Boolean = false,
    val password: String = "",
    val confirmationPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val showValidationWarning: Boolean = false,
    val isUsernameValid: Boolean = false,
    val isEmailValid: Boolean = false,
    val isPasswordValid: Boolean = false,
    val isConfirmationPasswordValid: Boolean = false,
    val birthDateError: BirthDateError? = null,
    val registrationErrorMessage: String? = null
)
