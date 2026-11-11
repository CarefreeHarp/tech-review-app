package com.example.devicersapp.ui.screens.access

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Representa el estado visible de la pantalla de acceso.
 *
 * @param windowSize Categoría del ancho disponible, calculada por el ViewModel.
 * @param contentWidthFraction Fracción del ancho disponible ocupada por el contenido centrado.
 */
data class AccessState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val signInErrorMessage: String? = null,
    val signInErrorMessageResId: Int? = null,
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f
)
