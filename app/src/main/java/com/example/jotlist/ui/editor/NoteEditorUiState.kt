package com.example.jotlist.ui.editor

data class NoteEditorUiState(
    /** True when changing an existing note, false when adding a new one. */
    val isEditing: Boolean,
    val title: String = "",
    val description: String = "",
    /** The user tried to save without a title. */
    val isTitleMissing: Boolean = false,
    /** The existing note is being read. */
    val isLoading: Boolean = false,
    /** The existing note could not be read, so there is nothing to edit. */
    val isLoadFailed: Boolean = false,
    /** The note is saved and the screen should close. */
    val isSaved: Boolean = false
)
