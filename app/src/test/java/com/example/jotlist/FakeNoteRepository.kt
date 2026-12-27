package com.example.jotlist

import com.example.jotlist.domain.model.Note
import com.example.jotlist.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Keeps notes in memory. Each add or update counts as newer than the one before. */
class FakeNoteRepository : NoteRepository {
    private val notes = MutableStateFlow<List<Note>>(emptyList())
    private var lastId = 0L
    private var now = 0L

    /** When set, reading the list or deleting fails with this error. */
    var readError: Exception? = null
    var deleteError: Exception? = null

    override fun observeNotes(): Flow<List<Note>> = flow {
        readError?.let { throw it }
        emitAll(notes.map { all -> all.sortedByDescending { it.updatedAt } })
    }

    override suspend fun getNote(id: Long): Note? = notes.first().find { it.id == id }

    override suspend fun addNote(title: String, description: String): Long {
        val note = Note(++lastId, title, description, ++now)
        notes.update { it + note }
        return note.id
    }

    override suspend fun updateNote(id: Long, title: String, description: String) {
        checkNotNull(getNote(id)) { "Note $id does not exist" }
        val updated = Note(id, title, description, ++now)
        notes.update { all -> all.map { if (it.id == id) updated else it } }
    }

    override suspend fun deleteNote(id: Long) {
        deleteError?.let { throw it }
        notes.update { all -> all.filterNot { it.id == id } }
    }
}
