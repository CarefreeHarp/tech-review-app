package com.example.devicersapp.ui.models

/**
 * Datos iniciales del perfil, vinculados a la identidad de Firebase Auth.
 *
 * @param isEmailVerified true cuando la cuenta llega verificada, como ocurre con los proveedores sociales.
 */
data class UserDraft(
    val firebaseUid: String,
    val email: String,
    val username: String,
    val profileImageUrl: String?,
    val isEmailVerified: Boolean = false
)

/** Actualización parcial; null significa conservar el valor actual. */
data class UserChanges(
    val username: String? = null,
    val biography: String? = null,
    val profileImageUrl: String? = null,
    val isEmailVerified: Boolean? = null
)

/** Proyección pública sin rellenar artificialmente un perfil privado completo. */
data class UserSummary(
    val id: Int,
    val username: String,
    val biography: String?,
    val profileImageUrl: String?,
    val isEmailVerified: Boolean = false
)

/** Proyecta únicamente los campos públicos que necesita una lista de usuarios. */
fun UserInfo.toUserSummary() = UserSummary(
    id,
    username,
    biography,
    profileImageUrl,
    isEmailVerified
)
