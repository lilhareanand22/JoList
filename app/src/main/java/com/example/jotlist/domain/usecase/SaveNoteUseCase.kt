package com.example.jotlist.domain.usecase

import com.example.jotlist.domain.Note
import com.example.jotlist.domain.NoteRepository
import javax.inject.Inject

/** Adds a new note or updates an existing one. */
class SaveNoteUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend operator fun invoke(note: Note) {
        require(note.title.isNotBlank()) { "A note needs a title" }

        if (note.id == 0L) repository.addNote(note) else repository.updateNote(note)
    }
}
