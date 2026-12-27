package com.example.jotlist.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jotlist.domain.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class NoteListViewModel @Inject constructor(
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val loadAttempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<NoteListUiState> = loadAttempt
        .flatMapLatest { observeState() }
        .stateIn(
            scope = viewModelScope,
            // Keeps the list loaded through a screen rotation.
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NoteListUiState.Loading
        )

    private val _deleteFailures = Channel<Unit>(Channel.BUFFERED)

    /** Emits once for each delete that failed, so the screen can show a short message. */
    val deleteFailures: Flow<Unit> = _deleteFailures.receiveAsFlow()

    /** Reads the notes again after [NoteListUiState.Error]. */
    fun retry() = loadAttempt.update { it + 1 }

    /** Call only after the user has confirmed. The list updates by itself. */
    fun deleteNote(id: Long) {
        viewModelScope.launch {
            try {
                noteRepository.deleteNote(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _deleteFailures.send(Unit)
            }
        }
    }

    private fun observeState(): Flow<NoteListUiState> = noteRepository.observeNotes()
        .map { notes ->
            if (notes.isEmpty()) NoteListUiState.Empty else NoteListUiState.Content(notes)
        }
        .catch { emit(NoteListUiState.Error) }
}
