package com.example.jotlist.ui.list

import com.example.jotlist.domain.model.Note

sealed interface NoteListUiState {
    /** Notes have not been read yet. Kept apart from [Empty] so "no notes" never flashes. */
    data object Loading : NoteListUiState

    data object Empty : NoteListUiState

    /** Always holds at least one note, newest first. */
    data class Content(val notes: List<Note>) : NoteListUiState

    /** Notes could not be read. */
    data object Error : NoteListUiState
}
