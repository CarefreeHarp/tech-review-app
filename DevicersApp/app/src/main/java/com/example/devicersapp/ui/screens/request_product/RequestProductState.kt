package com.example.devicersapp.ui.screens.request_product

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
    val canSendRequest: Boolean = false,
    val submitting: Boolean = false,
    val submitted: Boolean = false,
    @param:androidx.annotation.StringRes val error: Int? = null
)
