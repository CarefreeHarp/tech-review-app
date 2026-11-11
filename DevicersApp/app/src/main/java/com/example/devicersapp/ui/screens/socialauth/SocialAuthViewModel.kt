package com.example.devicersapp.ui.screens.socialauth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.AuthRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.utils.Utils
import com.example.devicersapp.ui.models.UserDraft
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuthWebException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Coordina proveedor → sesión de Firebase → perfil de Devicers, sin mantener una sesión paralela.
 *
 * Los proveedores representan cuentas independientes, aunque compartan correo. Esto requiere mantener
 * habilitada en Firebase la opción de varias cuentas por proveedor; aquí no se vinculan credenciales.
 * Las validaciones del username y las decisiones de carga pertenecen a este ViewModel.
 */
@HiltViewModel
class SocialAuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val users: UserRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(SocialAuthState())
    val uiState: StateFlow<SocialAuthState> = mutableState.asStateFlow()

    /** Ajusta el ancho como en acceso sin reiniciar el proveedor ni perder el nombre escrito. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        mutableState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                }
            )
        }
    }

    /** Evita relanzar el proveedor al recrear la vista mientras se conserva el ViewModel. */
    fun beginAuthentication(): Boolean {
        var shouldStart = false
        mutableState.update { state ->
            shouldStart = !state.authenticationStarted
            state.copy(authenticationStarted = true)
        }
        return shouldStart
    }

    /**
     * Abre el selector de Google y entrega a Firebase un ID token: una prueba de identidad, no una contraseña.
     * Firebase valida esa prueba y crea o reutiliza la cuenta correspondiente antes de consultar el perfil.
     */
    fun startGoogle(
        activity: Activity,
        onSuccess: () -> Unit,
        onCancel: () -> Unit
    ) {
        mutableState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                // El plugin Google Services genera este recurso desde el cliente OAuth web de
                // google-services.json. No debe sustituirse por el ID del cliente Android.
                val option = GetSignInWithGoogleOption.Builder(
                    activity.getString(R.string.default_web_client_id)
                ).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val result = CredentialManager.create(activity).getCredential(
                    context = activity,
                    request = request
                )
                // Credential Manager admite varios tipos de credenciales; solo aceptamos el token de Google.
                val credential = result.credential as? CustomCredential
                    ?: error("Credencial de Google inválida")
                check(credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                auth.signInWithGoogle(token).getOrThrow()
                loadProfile(onSuccess)
            } catch (cancelled: GetCredentialCancellationException) {
                onCancel()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showError(activity.getString(R.string.social_auth_error))
            }
        }
    }

    /** Intercambia el token de Facebook y comprueba si la cuenta ya tiene perfil. */
    fun finishFacebook(
        token: String,
        errorMessage: String,
        onSuccess: () -> Unit
    ) {
        mutableState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                auth.signInWithFacebook(token).getOrThrow()
                loadProfile(onSuccess)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showError(errorMessage)
            }
        }
    }

    /** Ejecuta la autorización de GitHub y consulta el perfil de la sesión resultante. */
    fun startGithub(
        activity: Activity,
        onSuccess: () -> Unit,
        onCancel: () -> Unit
    ) {
        mutableState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                auth.signInWithGithub(activity).getOrThrow()
                loadProfile(onSuccess)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val webError = error.cause as? FirebaseAuthWebException
                if (webError?.errorCode == "ERROR_WEB_CONTEXT_CANCELED") {
                    onCancel()
                } else {
                    showError(activity.getString(R.string.social_auth_error))
                }
            }
        }
    }

    /** Publica un error sin perder el estado de la pantalla. */
    fun showError(message: String) {
        mutableState.update {
            it.copy(
                isLoading = false,
                errorMessage = message
            )
        }
    }

    /** Conserva el nombre elegido para el perfil nuevo. */
    fun onUsernameChange(username: String) {
        mutableState.update {
            it.copy(
                username = username,
                errorMessage = null
            )
        }
    }

    /**
     * Crea el perfil para el UID de Firebase actual mediante el mecanismo existente de createIfMissing.
     * La fuente de usuarios asigna el ID entero interno; no se usa el correo como identificador.
     * El username solo debe ser no vacío tras recortarlo: puede coincidir con el de otro perfil.
     */
    fun createProfile(
        emptyNameMessage: String,
        errorMessage: String,
        onSuccess: () -> Unit
    ) {
        val username = mutableState.value.username.trim()
        if (username.isEmpty()) {
            showError(emptyNameMessage)
            return
        }
        if (mutableState.value.isLoading) return
        mutableState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                // Se toman únicamente el correo y la foto disponibles en Firebase; no se consulta
                // el perfil completo del proveedor ni se almacena su token en el documento del usuario.
                val user = checkNotNull(Utils.getCurrentUser())
                users.createIfMissing(
                    UserDraft(
                        firebaseUid = Utils.getCurrentUserId(),
                        email = user.email.orEmpty(),
                        username = username,
                        profileImageUrl = user.photoUrl?.toString(),
                        // Google, Facebook y GitHub ya validaron la cuenta, así que se crea verificada de una vez.
                        isEmailVerified = true
                    )
                )
                users.registerFcmToken()
                onSuccess()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showError(errorMessage)
            }
        }
    }

    /**
     * Cierra la sesión de Firebase y regresa a la pantalla anterior.
     * No elimina una cuenta que Firebase ya haya creado ni revoca el permiso concedido al proveedor.
     */
    fun cancel(onCancel: () -> Unit) {
        auth.signOut()
        onCancel()
    }

    /**
     * Busca por UID, nunca por correo: repetir el acceso con la misma identidad reutiliza su perfil.
     * Si falta, la autenticación ya terminó, pero se espera el username antes de crear datos en Firestore.
     * Esta comprobación pertenece al flujo social; no añade recuperación general a la pantalla inicial.
     */
    private suspend fun loadProfile(onSuccess: () -> Unit) {
        val profile = users.findByFirebaseUid(Utils.getCurrentUserId())
        if (profile == null) {
            mutableState.update {
                it.copy(
                    isLoading = false,
                    needsUsername = true
                )
            }
        } else {
            // Los perfiles sociales creados antes de la verificación se marcan al volver a iniciar sesión.
            if (!profile.isEmailVerified) users.markEmailVerified(profile.id)
            users.registerFcmToken()
            onSuccess()
        }
    }
}
