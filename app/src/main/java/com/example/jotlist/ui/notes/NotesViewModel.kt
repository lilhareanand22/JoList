package com.example.jotlist.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jotlist.domain.Note
import com.example.jotlist.domain.usecase.DeleteNoteUseCase
import com.example.jotlist.domain.usecase.GetNotesUseCase
import com.example.jotlist.domain.usecase.SaveNoteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotesUiState(
    val isLoading: Boolean = true,
    val notes: List<Note> = emptyList(),
    /** The note open in the add/edit dialog, or null when the dialog is closed. */
    val editingNote: Note? = null
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val getNotesUseCase: GetNotesUseCase,
    private val saveNoteUseCase: SaveNoteUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    // One-time event: emitted after a note is deleted so the screen can show a snackbar.
    private val _noteDeleted = Channel<Unit>(Channel.BUFFERED)
    val noteDeleted: Flow<Unit> = _noteDeleted.receiveAsFlow()

    init {
        viewModelScope.launch {
            getNotesUseCase().collect { notes ->
                _uiState.update { it.copy(isLoading = false, notes = notes) }
            }
        }
    }

    fun onAddClick() = _uiState.update { it.copy(editingNote = Note()) }

    fun onEditClick(note: Note) = _uiState.update { it.copy(editingNote = note) }

    fun onDismissDialog() = _uiState.update { it.copy(editingNote = null) }

    fun onSaveClick(title: String, description: String) {
        val note = _uiState.value.editingNote ?: return
        onDismissDialog()
        viewModelScope.launch {
            saveNoteUseCase(note.copy(title = title.trim(), description = description.trim()))
        }
    }

    fun onDeleteClick(note: Note) {
        viewModelScope.launch {
            deleteNoteUseCase(note)
            _noteDeleted.send(Unit)
        }
    }
}
