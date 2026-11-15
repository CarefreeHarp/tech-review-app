package com.example.devicersapp.ui.models

/**
 * Datos iniciales del perfil, vinculados a la identidad de Firebase Auth.
 *
 * @param isEmailVerified true cuando la cuenta llega verificada, como ocurre con los proveedores sociales.
 * @param birthDate Fecha de nacimiento AAAA-MM-DD, o `null` si la persona no la escribió.
 */
data class UserDraft(
    val firebaseUid: String,
    val email: String,
    val username: String,
    val profileImageUrl: String?,
    val isEmailVerified: Boolean = false,
    val birthDate: String? = null
)

/**
 * Actualización parcial; null significa conservar el valor actual.
 *
 * @param birthDate Fecha AAAA-MM-DD; una cadena vacía borra la fecha guardada.
 */
data class UserChanges(
    val username: String? = null,
    val biography: String? = null,
    val profileImageUrl: String? = null,
    val isEmailVerified: Boolean? = null,
    val birthDate: String? = null
)

/**
 * Proyección pública sin rellenar artificialmente un perfil privado completo.
 *
 * @param isBirthdayToday Indica si hoy es su cumpleaños; la proyección pública nunca lleva la fecha.
 */
data class UserSummary(
    val id: Int,
    val username: String,
    val biography: String?,
    val profileImageUrl: String?,
    val isEmailVerified: Boolean = false,
    val isBirthdayToday: Boolean = false
)

/** Proyecta únicamente los campos públicos que necesita una lista de usuarios. */
fun UserInfo.toUserSummary() = UserSummary(
    id,
    username,
    biography,
    profileImageUrl,
    isEmailVerified,
    isBirthdayToday(birthDate)
)
