package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.UserNoteInfo

/** Lee y escribe la nota corta de cada usuario; las notas viven en el documento del usuario. */
interface NoteRemoteDataSource {
    /** Devuelve las notas guardadas de los usuarios indicados, vigentes o no; omite a quien no tiene nota. */
    suspend fun getNotes(userIds: Set<Int>): List<UserNoteInfo>

    /** Publica o reemplaza la nota del usuario con la hora del servidor. */
    suspend fun saveNote(userId: Int, text: String)

    /** Borra la nota del usuario. */
    suspend fun deleteNote(userId: Int)
}
