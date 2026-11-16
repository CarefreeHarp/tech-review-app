package com.example.devicersapp.data.dto.RequestDTO.firestore

import com.example.devicersapp.ui.models.*
import com.google.firebase.firestore.FieldValue

/** Campos de registro documental; la transacción asigna el ID y las fechas del servidor. */
data class CreateUserFirestoreDto(
    val firebase_uid: String,
    val email: String,
    val username: String,
    val profile_image_url: String?,
    val email_verified: Boolean,
    val birth_date: String?
) {
    fun fields(id: Int): Map<String, Any?> = mapOf(
        "id" to id,
        "firebase_uid" to firebase_uid,
        "email" to email,
        "username" to username,
        "profile_image_url" to profile_image_url,
        "email_verified" to email_verified,
        "birth_date" to birth_date,
        "superlikes_balance" to 0,
        "followers_count" to 0,
        "follows_count" to 0,
        "review_bookmarks_count" to 0,
        "biography" to "",
        "notifications_last_viewed_at" to null,
        "is_active" to true,
        "created_at" to FieldValue.serverTimestamp(),
        "updated_at" to FieldValue.serverTimestamp()
    )
}

/** Traduce el borrador común al formato persistido. */
fun UserDraft.toCreateUserFirestoreDto() = CreateUserFirestoreDto(
    firebaseUid,
    email,
    username,
    profileImageUrl,
    isEmailVerified,
    birthDate
)

/** Actualización parcial: las claves ausentes conservan su valor almacenado. */
data class UpdateUserFirestoreDto(
    val username: String?,
    val biography: String?,
    val profile_image_url: String?,
    val email_verified: Boolean?,
    val birth_date: String?
) {
    fun fields(): Map<String, Any> = buildMap {
        username?.let {
            put(
                "username",
                it
            )
        }
        biography?.let {
            put(
                "biography",
                it
            )
        }
        profile_image_url?.let {
            put(
                "profile_image_url",
                it
            )
        }
        email_verified?.let {
            put(
                "email_verified",
                it
            )
        }
        // La cadena vacía significa que la persona borró su fecha, así que el campo desaparece del documento.
        birth_date?.let {
            put(
                "birth_date",
                if (it.isEmpty()) FieldValue.delete() else it
            )
        }
        put(
            "updated_at",
            FieldValue.serverTimestamp()
        )
    }
}

/** Traduce los cambios sin enviar como null los campos omitidos. */
fun UserChanges.toUpdateUserFirestoreDto() = UpdateUserFirestoreDto(
    username,
    biography,
    profileImageUrl,
    isEmailVerified,
    birthDate
)

/** Token FCM del dispositivo con sesión iniciada; null elimina el campo del documento. */
data class UpdateUserFcmTokenFirestoreDto(val fcm_token: String?) {
    fun fields(): Map<String, Any> = mapOf("fcm_token" to (fcm_token ?: FieldValue.delete()))
}
