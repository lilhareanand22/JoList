package com.example.jotlist.ui.list

import com.example.jotlist.FakeNoteRepository
import com.example.jotlist.MainDispatcherRule
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNoteRepository()
    private val viewModel by lazy { NoteListViewModel(repository) }

    @Test
    fun noNotes_goesFromLoadingToEmpty() = runTest {
        val states = collectStates()

        assertEquals(listOf(NoteListUiState.Loading, NoteListUiState.Empty), states)
    }

    @Test
    fun savedNotes_goFromLoadingToContentWithoutShowingEmpty() = runTest {
        repository.addNote("Milk", "")
        repository.addNote("Bread", "")

        val states = collectStates()

        assertEquals(NoteListUiState.Loading, states.first())
        assertEquals(2, states.size)
        assertEquals(listOf("Bread", "Milk"), titles())
    }

    @Test
    fun addedAndUpdatedNotes_appearWithoutRefreshing() = runTest {
        collectStates()

        val milk = repository.addNote("Milk", "")
        repository.addNote("Bread", "")
        runCurrent()
        assertEquals(listOf("Bread", "Milk"), titles())

        repository.updateNote(milk, "Oat milk", "")
        runCurrent()
        assertEquals(listOf("Oat milk", "Bread"), titles())
    }

    @Test
    fun deleteNote_removesOnlyThatNote() = runTest {
        val milk = repository.addNote("Milk", "")
        repository.addNote("Bread", "")
        collectStates()

        viewModel.deleteNote(milk)
        runCurrent()

        assertEquals(listOf("Bread"), titles())
    }

    @Test
    fun deletingTheLastNote_showsEmpty() = runTest {
        val milk = repository.addNote("Milk", "")
        collectStates()

        viewModel.deleteNote(milk)
        runCurrent()

        assertEquals(NoteListUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun failedRead_showsErrorAndRetryLoadsNotes() = runTest {
        repository.addNote("Milk", "")
        repository.readError = IOException("disk")
        val states = collectStates()
        assertEquals(listOf(NoteListUiState.Loading, NoteListUiState.Error), states)

        viewModel.retry()
        runCurrent()
        assertEquals(NoteListUiState.Error, viewModel.uiState.value)

        repository.readError = null
        viewModel.retry()
        runCurrent()
        assertEquals(listOf("Milk"), titles())
    }

    @Test
    fun failedDelete_reportsOnceAndKeepsList() = runTest {
        val milk = repository.addNote("Milk", "")
        repository.deleteError = IOException("disk")
        collectStates()
        val failures = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.deleteFailures.toList(failures) }

        viewModel.deleteNote(milk)
        runCurrent()

        assertEquals(1, failures.size)
        assertEquals(listOf("Milk"), titles())
    }

    @Test
    fun successfulDelete_reportsNoFailure() = runTest {
        val milk = repository.addNote("Milk", "")
        collectStates()
        val failures = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.deleteFailures.toList(failures) }

        viewModel.deleteNote(milk)
        runCurrent()

        assertEquals(0, failures.size)
    }

    /** Observes the state like the screen does, and returns everything it has shown. */
    private fun TestScope.collectStates(): List<NoteListUiState> {
        val states = mutableListOf<NoteListUiState>()
        backgroundScope.launch { viewModel.uiState.toList(states) }
        runCurrent()
        return states
    }

    private fun titles() =
        (viewModel.uiState.value as NoteListUiState.Content).notes.map { it.title }
}
