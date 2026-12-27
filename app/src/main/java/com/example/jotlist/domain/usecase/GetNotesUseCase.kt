package com.example.jotlist.domain.usecase

import com.example.jotlist.domain.Note
import com.example.jotlist.domain.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetNotesUseCase @Inject constructor(private val repository: NoteRepository) {
    operator fun invoke(): Flow<List<Note>> = repository.getNotes()
}
