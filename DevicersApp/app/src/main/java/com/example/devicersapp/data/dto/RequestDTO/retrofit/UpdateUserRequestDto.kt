package com.example.devicersapp.data.dto.RequestDTO.retrofit

import com.example.devicersapp.ui.models.UserChanges

/**
 * Campos editables; Gson omite null para conservar el valor existente.
 *
 * La fecha de nacimiento no se envía: solo existe en Firestore y Express rechaza los campos que no conoce.
 */
data class UpdateUserRequestDto(
    val username: String?,
    val biography: String?,
    val profile_image_url: String?,
    val email_verified: Boolean?
)

/** Traduce la actualización común al cuerpo HTTP. */
fun UserChanges.toUpdateUserRequestDto() = UpdateUserRequestDto(
    username,
    biography,
    profileImageUrl,
    isEmailVerified
)
