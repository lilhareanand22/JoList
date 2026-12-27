package com.example.jotlist.data

import com.example.jotlist.domain.model.Note
import com.example.jotlist.domain.repository.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomNoteRepository @Inject constructor(
    private val noteDao: NoteDao,
    private val clock: Clock
) : NoteRepository {

    override fun observeNotes(): Flow<List<Note>> =
        noteDao.observeAll().map { notes -> notes.map { it.toNote() } }

    override suspend fun getNote(id: Long): Note? = noteDao.getById(id)?.toNote()

    override suspend fun addNote(title: String, description: String): Long =
        noteDao.insert(
            NoteEntity(title = title, description = description, updatedAt = clock.nowMillis())
        )

    override suspend fun updateNote(id: Long, title: String, description: String) {
        val changed = noteDao.update(
            NoteEntity(
                id = id,
                title = title,
                description = description,
                updatedAt = clock.nowMillis()
            )
        )
        check(changed == 1) { "Note $id does not exist" }
    }

    override suspend fun deleteNote(id: Long) = noteDao.deleteById(id)
}
