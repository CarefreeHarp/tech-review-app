package com.example.devicersapp.data.datasource

import android.app.Activity
import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Encapsula Firebase Authentication, que mantiene la sesión tanto con Firestore como con Retrofit.
 * Autenticar crea o reutiliza una cuenta de Firebase; el perfil de Devicers se gestiona por separado.
 * Los métodos sociales inician sesión sin vincular credenciales ni buscar cuentas por correo.
 */
class AuthRemoteDataSource @Inject constructor(private val auth: FirebaseAuth) {
    val currentUser: FirebaseUser? get() = auth.currentUser
    suspend fun signIn(
        email: String,
        password: String
    ) {
        auth.signInWithEmailAndPassword(
            email,
            password
        ).await()
    }

    suspend fun signUp(
        email: String,
        password: String
    ) {
        auth.createUserWithEmailAndPassword(
            email,
            password
        ).await()
    }

    /** Convierte el ID token de Google en una credencial que Firebase valida para establecer su sesión. */
    suspend fun signInWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(
            idToken,
            null
        )
        auth.signInWithCredential(credential).await()
    }

    /** Convierte el access token obtenido por el SDK de Meta en una credencial de Firebase. */
    suspend fun signInWithFacebook(accessToken: String) {
        val credential = FacebookAuthProvider.getCredential(accessToken)
        auth.signInWithCredential(credential).await()
    }

    /**
     * Delega en Firebase la autorización web de GitHub y el establecimiento de la sesión.
     * pendingAuthResult recupera una operación OAuth pendiente, por ejemplo tras recrearse la actividad,
     * para no abrir otro flujo. No es una copia de la sesión ni un perfil de usuario.
     */
    suspend fun signInWithGithub(activity: Activity) {
        val pending = auth.pendingAuthResult
        if (pending != null) {
            pending.await()
        } else {
            auth.startActivityForSignInWithProvider(
                activity,
                OAuthProvider.newBuilder("github.com").build()
            ).await()
        }
    }

    /**
     * Pide a Firebase que envíe el correo con el enlace para crear una contraseña nueva.
     * Solo aplica a cuentas de correo y contraseña; las cuentas sociales son independientes.
     */
    suspend fun sendPasswordResetEmail(email: String) {
        // Sin esta indicación, Firebase usa el idioma de la plantilla de la consola (inglés por defecto).
        auth.setLanguageCode("es")
        auth.sendPasswordResetEmail(email).await()
    }

    /** Envía a la cuenta actual el correo con el enlace que confirma que la dirección le pertenece. */
    suspend fun sendEmailVerification() {
        val user = checkNotNull(auth.currentUser) { "Usuario no autenticado" }
        auth.setLanguageCode("es")
        user.sendEmailVerification().await()
    }

    /**
     * Consulta de nuevo la cuenta en Firebase y devuelve si su correo ya está verificado.
     * La copia local de la cuenta no cambia sola cuando el usuario pulsa el enlace en otra aplicación.
     */
    suspend fun reloadEmailVerification(): Boolean {
        val user = checkNotNull(auth.currentUser) { "Usuario no autenticado" }
        user.reload().await()
        return auth.currentUser?.isEmailVerified == true
    }

    fun signOut() {
        auth.signOut()
    }

    /** Actualiza la imagen de la cuenta autenticada usando la instancia inyectada. */
    suspend fun updateProfileImage(url: String) {
        val user = checkNotNull(auth.currentUser) { "Usuario no autenticado" }
        user.updateProfile(UserProfileChangeRequest.Builder().setPhotoUri(url.toUri()).build()).await()
    }
}
