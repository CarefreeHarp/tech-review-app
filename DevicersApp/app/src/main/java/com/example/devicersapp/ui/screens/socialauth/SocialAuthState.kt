package com.example.devicersapp.ui.screens.socialauth

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Estado de la pantalla social; la sesión real pertenece a Firebase Authentication.
 *
 * El recorrido habitual es carga del proveedor → consulta del perfil → formulario si falta el perfil.
 * Cuando el perfil existe o se guarda, el ViewModel solicita navegar a Home mediante un callback.
 *
 * @property authenticationStarted Evita abrir otra vez el proveedor al recrear la vista con el mismo ViewModel.
 * @property isLoading Muestra la espera y bloquea el formulario durante autenticación o guardado.
 * @property needsUsername Indica que la cuenta de Firebase todavía necesita un perfil de Devicers.
 * @property username Conserva el texto del formulario, incluso cuando falla su guardado.
 * @property errorMessage Mensaje visible del último fallo; null indica que no hay un error que mostrar.
 */
data class SocialAuthState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val authenticationStarted: Boolean = false,
    val isLoading: Boolean = true,
    val needsUsername: Boolean = false,
    val username: String = "",
    val errorMessage: String? = null
)
