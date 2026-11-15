package com.example.devicersapp.ui.models

/**
 * Preferencias de visibilidad asociadas a una cuenta.
 */
data class UserPreferences(
    val isPrivateAccount: Boolean = false,
    val hideLikeCounts: Boolean = false
)
