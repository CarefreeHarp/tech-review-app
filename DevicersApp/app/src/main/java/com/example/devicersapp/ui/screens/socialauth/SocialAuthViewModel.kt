package com.example.devicersapp.ui.screens.socialauth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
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

/** Coordina la sesión social y la creación del perfil de la cuenta autenticada. */
@HiltViewModel
class SocialAuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val users: UserRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(SocialAuthState())
    val uiState: StateFlow<SocialAuthState> = mutableState.asStateFlow()

    /** Evita relanzar el proveedor al recrear la vista mientras se conserva el ViewModel. */
    fun beginAuthentication(): Boolean {
        var shouldStart = false
        mutableState.update { state ->
            shouldStart = !state.authenticationStarted
            state.copy(authenticationStarted = true)
        }
        return shouldStart
    }

    /** Solicita una cuenta de Google y entrega su credencial a Firebase. */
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

    /** Guarda un perfil solo para el UID autenticado; no modifica perfiles existentes. */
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
                val user = checkNotNull(Utils.getCurrentUser())
                users.createIfMissing(
                    UserDraft(
                        firebaseUid = Utils.getCurrentUserId(),
                        email = user.email.orEmpty(),
                        username = username,
                        profileImageUrl = user.photoUrl?.toString()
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

    /** Cierra una sesión social cuyo perfil se canceló antes de completarse. */
    fun cancel(onCancel: () -> Unit) {
        auth.signOut()
        onCancel()
    }

    /** Reutiliza por UID el perfil existente o solicita el nombre para crear uno nuevo. */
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
            users.registerFcmToken()
            onSuccess()
        }
    }
}
