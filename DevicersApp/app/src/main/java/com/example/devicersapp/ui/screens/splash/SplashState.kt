package com.example.devicersapp.ui.screens.splash

import com.example.devicersapp.ui.models.Holiday

/**
 * Representa el resultado observable de comprobar la sesión al abrir la aplicación.
 *
 * @param holiday Festividad del día; cuando existe, la bienvenida muestra su saludo en lugar de solo cargar.
 */
data class SplashState(
    val isUserAuthenticated: Boolean? = null,
    val holiday: Holiday? = null
)
