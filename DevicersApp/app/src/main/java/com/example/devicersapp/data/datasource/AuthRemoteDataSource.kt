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

/** Encapsula Firebase Auth, compartido por ambas opciones de persistencia de datos. */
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

    /** Autentica la identidad de Google sin vincularla a otra cuenta. */
    suspend fun signInWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(
            idToken,
            null
        )
        auth.signInWithCredential(credential).await()
    }

    /** Autentica la identidad de Facebook sin vincularla a otra cuenta. */
    suspend fun signInWithFacebook(accessToken: String) {
        val credential = FacebookAuthProvider.getCredential(accessToken)
        auth.signInWithCredential(credential).await()
    }

    /** Inicia el flujo OAuth de GitHub o recupera el resultado pendiente de una actividad recreada. */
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

    fun signOut() {
        auth.signOut()
    }

    /** Actualiza la imagen de la cuenta autenticada usando la instancia inyectada. */
    suspend fun updateProfileImage(url: String) {
        val user = checkNotNull(auth.currentUser) { "Usuario no autenticado" }
        user.updateProfile(UserProfileChangeRequest.Builder().setPhotoUri(url.toUri()).build()).await()
    }
}
