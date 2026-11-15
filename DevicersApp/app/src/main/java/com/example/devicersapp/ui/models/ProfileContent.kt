package com.example.devicersapp.ui.models

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** Representa la información visible en el encabezado de un perfil. */
data class ProfileContent(
    val id: String,
    @param:DrawableRes val avatarResId: Int,
    @param:StringRes val handleResId: Int,
    @param:StringRes val biographyResId: Int,
    val username: String? = null,
    val biography: String? = null,
    val imageUrl: String? = null,
    val stats: List<ProfileStatContent>,
    val isVerified: Boolean = false,
    val isAdmin: Boolean = false,
    // Solo es true el día del cumpleaños; el encabezado nunca recibe la fecha.
    val isBirthday: Boolean = false
)

/** Representa una estadística visible dentro de un perfil. */
data class ProfileStatContent(
    @param:StringRes val numberResId: Int,
    @param:StringRes val labelResId: Int,
    val number: String? = null
)

/**
 * Representa una reseña que el perfil guardó para leer más adelante.
 *
 * @param reviewId Identificador de una reseña existente. Sus datos se consultan mediante el repositorio de reseñas.
 */
data class SavedReviewContent(
    val reviewId: Int
)

/**
 * Representa un perfil devuelto por una búsqueda de usuarios.
 *
 * @param id Identificador único usado para conservar el estado de seguimiento de la tarjeta.
 * @param avatarResId Imagen de perfil del usuario encontrado.
 * @param handleResId Nombre de usuario del perfil.
 * @param interestsResId Intereses declarados por el perfil.
 * @param reviewCountResId Cantidad de reseñas que ha publicado.
 */
data class ProfileSearchResultContent(
    val id: String,
    @param:DrawableRes val avatarResId: Int,
    @param:StringRes val handleResId: Int,
    @param:StringRes val interestsResId: Int,
    @param:StringRes val reviewCountResId: Int,
    val username: String? = null,
    val biography: String? = null,
    val imageUrl: String? = null,
    val reviewCount: Int? = null,
    val isVerified: Boolean = false,
    val isBirthday: Boolean = false
)
