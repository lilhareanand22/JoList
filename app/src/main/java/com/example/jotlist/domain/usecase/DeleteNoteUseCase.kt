package com.example.jotlist.domain.usecase

import com.example.jotlist.domain.Note
import com.example.jotlist.domain.NoteRepository
import javax.inject.Inject

class DeleteNoteUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend operator fun invoke(note: Note) = repository.deleteNote(note)
}
