package com.example.devicersapp.ui.screens.forgot_password

/** Representa el estado visible completo de la pantalla de recuperación de contraseña. */
data class ForgotPasswordState(
    val email: String = "",
    val isSending: Boolean = false,
    val isEmailSent: Boolean = false,
    val errorMessage: String? = null,
    val errorMessageResId: Int? = null
)
