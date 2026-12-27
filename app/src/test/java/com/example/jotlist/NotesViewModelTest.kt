package com.example.jotlist

import com.example.jotlist.domain.Note
import com.example.jotlist.domain.NoteRepository
import com.example.jotlist.domain.usecase.DeleteNoteUseCase
import com.example.jotlist.domain.usecase.GetNotesUseCase
import com.example.jotlist.domain.usecase.SaveNoteUseCase
import com.example.jotlist.ui.notes.NotesViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NotesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNoteRepository()
    private lateinit var viewModel: NotesViewModel

    @Before
    fun setUp() {
        viewModel = NotesViewModel(
            GetNotesUseCase(repository),
            SaveNoteUseCase(repository),
            DeleteNoteUseCase(repository)
        )
    }

    @Test
    fun `add saves a trimmed note and closes the dialog`() {
        viewModel.onAddClick()
        viewModel.onSaveClick(" Milk ", "2 litres", "")

        assertEquals(listOf(Note(1, "Milk", "2 litres")), viewModel.uiState.value.notes)
        assertNull(viewModel.uiState.value.editingNote)
    }

    @Test
    fun `optional notes are saved trimmed`() {
        viewModel.onAddClick()
        viewModel.onSaveClick("Milk", "", " Buy today ")

        assertEquals("Buy today", viewModel.uiState.value.notes.first().notes)
    }

    @Test
    fun `edit changes the existing note`() {
        viewModel.onAddClick()
        viewModel.onSaveClick("Milk", "", "")

        viewModel.onEditClick(viewModel.uiState.value.notes.first())
        viewModel.onSaveClick("Bread", "Brown", "")

        assertEquals(listOf(Note(1, "Bread", "Brown")), viewModel.uiState.value.notes)
    }

    @Test
    fun `delete removes the note`() {
        viewModel.onAddClick()
        viewModel.onSaveClick("Milk", "", "")

        viewModel.onDeleteClick(viewModel.uiState.value.notes.first())

        assertEquals(emptyList<Note>(), viewModel.uiState.value.notes)
    }

    @Test
    fun `a note without a title is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SaveNoteUseCase(repository)(Note(title = " ")) }
        }
    }
}

private class FakeNoteRepository : NoteRepository {
    private val notes = MutableStateFlow<List<Note>>(emptyList())
    private var nextId = 1L

    override fun getNotes() = notes

    override suspend fun addNote(note: Note) = notes.update { it + note.copy(id = nextId++) }

    override suspend fun updateNote(note: Note) =
        notes.update { all -> all.map { if (it.id == note.id) note else it } }

    override suspend fun deleteNote(note: Note) = notes.update { it - note }
}
