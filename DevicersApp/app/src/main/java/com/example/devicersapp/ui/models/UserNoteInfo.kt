package com.example.devicersapp.ui.models

import java.time.Duration
import java.time.Instant

/**
 * Nota corta de un usuario, visible por 24 horas en la pantalla de chats de sus amigos mutuos.
 *
 * @param userId Autor de la nota.
 * @param username Nombre de usuario del autor, para mostrarlo bajo su foto.
 * @param profileImageUrl Foto del autor; nula si no tiene.
 * @param text Contenido de la nota, de máximo [MAX_LENGTH] caracteres.
 * @param createdAt Momento en que se publicó; define cuándo vence.
 */
data class UserNoteInfo(
    val userId: Int,
    val username: String,
    val profileImageUrl: String?,
    val text: String,
    val createdAt: Instant
) {
    /** Indica si la nota sigue vigente en [now]. */
    fun isActiveAt(now: Instant): Boolean = Duration.between(createdAt, now) < LIFETIME

    companion object {
        /** Cantidad máxima de caracteres de una nota. */
        const val MAX_LENGTH = 60

        /** Tiempo que una nota permanece visible. */
        val LIFETIME: Duration = Duration.ofHours(24)
    }
}

/**
 * Amigos mutuos: personas que el usuario sigue y que también lo siguen a él.
 *
 * @param followedIds Usuarios que sigue el usuario.
 * @param followerIds Usuarios que siguen al usuario.
 */
fun mutualFriendIds(followedIds: Set<Int>, followerIds: Set<Int>): Set<Int> = followedIds intersect followerIds
