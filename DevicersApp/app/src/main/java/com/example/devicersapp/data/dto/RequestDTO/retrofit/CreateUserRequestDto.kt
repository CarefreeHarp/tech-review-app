package com.example.devicersapp.data.dto.RequestDTO.retrofit

import com.example.devicersapp.ui.models.UserDraft

/**
 * Cuerpo de creación del perfil SQL; el UID debe coincidir con el token autenticado.
 *
 * La fecha de nacimiento no se envía: solo existe en Firestore y Express rechaza los campos que no conoce.
 */
data class CreateUserRequestDto(
    val firebase_uid: String,
    val email: String,
    val username: String,
    val profile_image_url: String?,
    val email_verified: Boolean
)

/** Traduce el modelo de registro al contrato HTTP. */
fun UserDraft.toCreateUserRequestDto() = CreateUserRequestDto(
    firebaseUid,
    email,
    username,
    profileImageUrl,
    isEmailVerified
)
