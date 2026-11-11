package com.example.devicersapp.ui.screens.forgot_password

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/** Representa el estado visible completo de la pantalla de recuperación de contraseña. */
data class ForgotPasswordState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val email: String = "",
    val isSending: Boolean = false,
    val isEmailSent: Boolean = false,
    val errorMessage: String? = null,
    val errorMessageResId: Int? = null
)
