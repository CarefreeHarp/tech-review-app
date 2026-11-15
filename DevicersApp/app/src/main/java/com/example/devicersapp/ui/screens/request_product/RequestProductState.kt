package com.example.devicersapp.ui.screens.request_product

import android.net.Uri
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/** Representa el formulario y las validaciones de la solicitud de un producto. */
data class RequestProductState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val productName: String = "",
    val category: String = "",
    val brand: String = "",
    val releaseDate: String = "",
    val showReleaseDatePicker: Boolean = false,
    val isReleaseDateValid: Boolean = true,
    val showReleaseDateError: Boolean = false,
    val showValidationErrors: Boolean = false,
    // Foto local elegida en la galería; solo se sube a Storage al enviar la solicitud.
    val selectedPhoto: Uri? = null,
    val canSendRequest: Boolean = false,
    val submitting: Boolean = false,
    val submitted: Boolean = false,
    @param:androidx.annotation.StringRes val error: Int? = null
)
