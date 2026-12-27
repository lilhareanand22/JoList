package com.example.jotlist.data

import com.example.jotlist.domain.Note
import com.example.jotlist.domain.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoteRepositoryImpl(private val dao: NoteDao) : NoteRepository {

    override fun getNotes(): Flow<List<Note>> =
        dao.getNotes().map { entities -> entities.map { it.toNote() } }

    override suspend fun addNote(note: Note) = dao.insert(note.toEntity())

    override suspend fun updateNote(note: Note) = dao.update(note.toEntity())

    override suspend fun deleteNote(note: Note) = dao.delete(note.toEntity())
}
