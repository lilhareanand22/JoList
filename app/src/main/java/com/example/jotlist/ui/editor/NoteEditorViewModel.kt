package com.example.jotlist.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jotlist.domain.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    /** Null when adding a new note. */
    private val noteId: Long? = savedStateHandle.get<Long>(NOTE_ID_ARG)?.takeIf { it != NO_NOTE_ID }

    // Compose state rather than a StateFlow: text fields can lose characters or move the cursor
    // when their text comes back to them late.
    var uiState by mutableStateOf(
        NoteEditorUiState(
            isEditing = noteId != null,
            title = savedStateHandle[KEY_TITLE] ?: "",
            description = savedStateHandle[KEY_DESCRIPTION] ?: ""
        )
    )
        private set

    private var isSaving = false

    private val _saveFailures = Channel<Unit>(Channel.BUFFERED)

    /** Emits once for each save that failed, so the screen can show a short message. */
    val saveFailures: Flow<Unit> = _saveFailures.receiveAsFlow()

    init {
        // Read only once, so that a restored draft is not replaced by the stored note.
        if (savedStateHandle.get<Boolean>(KEY_IS_LOADED) != true) loadNote()
    }

    fun onTitleChange(title: String) {
        savedStateHandle[KEY_TITLE] = title
        uiState = uiState.copy(
            title = title,
            isTitleMissing = uiState.isTitleMissing && title.isBlank()
        )
    }

    fun onDescriptionChange(description: String) {
        savedStateHandle[KEY_DESCRIPTION] = description
        uiState = uiState.copy(description = description)
    }

    /** Reads the existing note into the draft. Also used to try again after a failure. */
    fun loadNote() {
        val id = noteId ?: return
        if (uiState.isLoading) return
        uiState = uiState.copy(isLoading = true, isLoadFailed = false)
        viewModelScope.launch {
            val note = try {
                noteRepository.getNote(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (note != null) {
                onTitleChange(note.title)
                onDescriptionChange(note.description)
                savedStateHandle[KEY_IS_LOADED] = true
            }
            uiState = uiState.copy(isLoading = false, isLoadFailed = note == null)
        }
    }

    /** Adds or updates the note. Does nothing while a save is running or after it succeeded. */
    fun save() {
        if (isSaving || uiState.isLoading || uiState.isLoadFailed) return
        val title = uiState.title.trim()
        if (title.isEmpty()) {
            uiState = uiState.copy(isTitleMissing = true)
            return
        }
        val description = uiState.description
        isSaving = true
        viewModelScope.launch {
            try {
                if (noteId == null) {
                    noteRepository.addNote(title, description)
                } else {
                    noteRepository.updateNote(noteId, title, description)
                }
                uiState = uiState.copy(isSaved = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                isSaving = false
                _saveFailures.send(Unit)
            }
        }
    }

    companion object {
        /** Name of the navigation argument that holds the id of the note to edit. */
        const val NOTE_ID_ARG = "noteId"

        /** Value of [NOTE_ID_ARG] when adding a new note. */
        const val NO_NOTE_ID = -1L

        private const val KEY_TITLE = "title"
        private const val KEY_DESCRIPTION = "description"
        private const val KEY_IS_LOADED = "isLoaded"
    }
}
