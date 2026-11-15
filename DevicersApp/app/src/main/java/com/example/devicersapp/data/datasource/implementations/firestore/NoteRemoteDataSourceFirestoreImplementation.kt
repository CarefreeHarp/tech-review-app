package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.NoteRemoteDataSource
import com.example.devicersapp.ui.models.UserNoteInfo
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

/**
 * Guarda la nota en los campos opcionales note_text y note_created_at de users/{userId}.
 * Vivir en el documento del usuario evita otra colección y una lectura extra por cada amigo.
 */
class NoteRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : NoteRemoteDataSource {
    private val users get() = firestore.collection("users")

    override suspend fun getNotes(userIds: Set<Int>): List<UserNoteInfo> {
        require(userIds.all { it > 0 })
        // whereIn admite hasta 10 valores por consulta, igual que en el resto de lecturas de usuarios.
        return userIds.chunked(10).flatMap { batch ->
            users.whereIn(
                FieldPath.documentId(),
                batch.map(Int::toString)
            ).get(Source.SERVER).await().documents
        }.mapNotNull { document ->
            val text = document.getString(NOTE_TEXT)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val createdAt = document.getTimestamp(NOTE_CREATED_AT) ?: return@mapNotNull null
            UserNoteInfo(
                userId = document.id.toInt(),
                username = document.getString("username").orEmpty(),
                profileImageUrl = document.getString("profile_image_url"),
                text = text,
                createdAt = Instant.ofEpochSecond(createdAt.seconds, createdAt.nanoseconds.toLong())
            )
        }
    }

    override suspend fun saveNote(userId: Int, text: String) {
        require(userId > 0 && text.isNotBlank())
        users.document(userId.toString()).update(
            mapOf(
                NOTE_TEXT to text,
                NOTE_CREATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override suspend fun deleteNote(userId: Int) {
        require(userId > 0)
        users.document(userId.toString()).update(
            mapOf(
                NOTE_TEXT to FieldValue.delete(),
                NOTE_CREATED_AT to FieldValue.delete()
            )
        ).await()
    }

    private companion object {
        const val NOTE_TEXT = "note_text"
        const val NOTE_CREATED_AT = "note_created_at"
    }
}
