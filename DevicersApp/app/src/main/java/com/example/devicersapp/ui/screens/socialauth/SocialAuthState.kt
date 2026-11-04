package com.example.devicersapp.ui.screens.socialauth

/** Representa la autenticación social y los datos necesarios para completar el perfil. */
data class SocialAuthState(
    val authenticationStarted: Boolean = false,
    val isLoading: Boolean = true,
    val needsUsername: Boolean = false,
    val username: String = "",
    val errorMessage: String? = null
)
