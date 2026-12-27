package com.example.jotlist.domain.repository

import com.example.jotlist.domain.model.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    /** Emits the current notes, newest first, and again after every change. */
    fun observeNotes(): Flow<List<Note>>

    suspend fun getNote(id: Long): Note?

    /** Returns the id of the new note. */
    suspend fun addNote(title: String, description: String): Long

    /** Throws [IllegalStateException] if the note no longer exists. */
    suspend fun updateNote(id: Long, title: String, description: String)

    suspend fun deleteNote(id: Long)
}
