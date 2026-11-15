package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.NoteRemoteDataSource
import com.example.devicersapp.ui.models.UserNoteInfo
import com.example.devicersapp.ui.models.mutualFriendIds
import java.time.Instant
import javax.inject.Inject

/**
 * Notas de usuarios: cada persona publica una nota corta que solo ven sus amigos mutuos
 * (quienes la siguen y a quienes ella sigue) durante 24 horas.
 */
class NoteRepository @Inject constructor(
    private val source: NoteRemoteDataSource,
    private val follows: FollowRepository
) {
    /** Nota vigente del propio usuario, o nula si no tiene o ya venció. */
    suspend fun getOwnNote(userId: Int, now: Instant = Instant.now()): UserNoteInfo? =
        source.getNotes(setOf(userId)).firstOrNull { it.isActiveAt(now) }

    /** Notas vigentes de los amigos mutuos, de la más reciente a la más antigua. */
    suspend fun getFriendNotes(userId: Int, now: Instant = Instant.now()): List<UserNoteInfo> {
        val followed = follows.getFollowedUserIds(userId)
        val followers = follows.getFollowers(userId).map { it.followerId }.toSet()
        val friends = mutualFriendIds(followed, followers) - userId
        if (friends.isEmpty()) return emptyList()
        return source.getNotes(friends)
            .filter { it.isActiveAt(now) }
            .sortedByDescending { it.createdAt }
    }

    /** Publica la nota recortada al máximo permitido; un texto vacío la borra. */
    suspend fun saveNote(userId: Int, text: String): Result<Unit> = repositoryResult {
        val clean = text.trim().take(UserNoteInfo.MAX_LENGTH)
        if (clean.isEmpty()) source.deleteNote(userId) else source.saveNote(userId, clean)
    }

    /** Borra la nota del usuario. */
    suspend fun deleteNote(userId: Int): Result<Unit> = repositoryResult { source.deleteNote(userId) }
}
