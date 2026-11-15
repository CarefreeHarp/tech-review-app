package com.example.devicersapp.notes

import com.example.devicersapp.data.datasource.NoteRemoteDataSource
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.NoteRepository
import com.example.devicersapp.ui.models.FollowInfo
import com.example.devicersapp.ui.models.UserNoteInfo
import com.example.devicersapp.ui.models.mutualFriendIds
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** Pruebas de las notas de usuarios con una fuente falsa: no se usa Firebase. */
class NoteRepositoryTest {

    private val now = Instant.parse("2026-11-15T12:00:00Z")

    /** Guarda las notas en memoria y registra lo que se pide guardar o borrar. */
    private class FakeNoteSource(var notes: List<UserNoteInfo>) : NoteRemoteDataSource {
        var requestedIds: Set<Int> = emptySet()
        var saved: Pair<Int, String>? = null
        var deletedUserId: Int? = null

        override suspend fun getNotes(userIds: Set<Int>): List<UserNoteInfo> {
            requestedIds = userIds
            return notes.filter { it.userId in userIds }
        }

        override suspend fun saveNote(userId: Int, text: String) {
            saved = userId to text
        }

        override suspend fun deleteNote(userId: Int) {
            deletedUserId = userId
        }
    }

    private fun note(userId: Int, hoursAgo: Long) = UserNoteInfo(
        userId = userId,
        username = "user$userId",
        profileImageUrl = null,
        text = "Nota de $userId",
        createdAt = now.minus(Duration.ofHours(hoursAgo))
    )

    /** Usuario 1 sigue a 2, 3 y 4; lo siguen 2, 3 y 5. Los amigos mutuos son 2 y 3. */
    private fun follows(): FollowRepository = mockk {
        coEvery { getFollowedUserIds(1) } returns setOf(2, 3, 4)
        coEvery { getFollowers(1) } returns listOf(2, 3, 5).map { FollowInfo(it, 1, null) }
    }

    @Test
    fun mutualFriendIds_keepsOnlyPeopleWhoFollowEachOther() {
        assertEquals(setOf(2, 3), mutualFriendIds(setOf(2, 3, 4), setOf(2, 3, 5)))
    }

    @Test
    fun note_expiresAfter24Hours() {
        assertTrue(note(2, 23).isActiveAt(now))
        assertFalse(note(2, 24).isActiveAt(now))
    }

    @Test
    fun getFriendNotes_onlyReadsMutualFriendsAndHidesExpiredNotes() = runBlocking {
        val source = FakeNoteSource(listOf(note(2, 1), note(3, 30), note(4, 1), note(5, 1)))
        val result = NoteRepository(source, follows()).getFriendNotes(1, now)
        assertEquals(setOf(2, 3), source.requestedIds)
        assertEquals(listOf(2), result.map { it.userId })
    }

    @Test
    fun getFriendNotes_sortsFromNewestToOldest() = runBlocking {
        val source = FakeNoteSource(listOf(note(2, 5), note(3, 1)))
        val result = NoteRepository(source, follows()).getFriendNotes(1, now)
        assertEquals(listOf(3, 2), result.map { it.userId })
    }

    @Test
    fun getOwnNote_returnsNullWhenItExpired() = runBlocking {
        val source = FakeNoteSource(listOf(note(1, 25)))
        assertNull(NoteRepository(source, follows()).getOwnNote(1, now))
    }

    @Test
    fun saveNote_trimsAndLimitsTheText_andBlankDeletesIt() = runBlocking {
        val source = FakeNoteSource(emptyList())
        val repository = NoteRepository(source, follows())
        repository.saveNote(1, "  " + "a".repeat(80) + "  ").getOrThrow()
        assertEquals(1 to "a".repeat(UserNoteInfo.MAX_LENGTH), source.saved)
        repository.saveNote(1, "   ").getOrThrow()
        assertEquals(1, source.deletedUserId)
    }
}
