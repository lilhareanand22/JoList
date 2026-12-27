package com.example.jotlist.ui.editor

import androidx.lifecycle.SavedStateHandle
import com.example.jotlist.FakeNoteRepository
import com.example.jotlist.MainDispatcherRule
import com.example.jotlist.domain.model.Note
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteEditorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNoteRepository()

    @Test
    fun add_savesTrimmedTitleAndDescriptionAsTyped() = runTest {
        val viewModel = editorForNewNote()
        assertFalse(viewModel.uiState.isEditing)

        viewModel.onTitleChange("  Shopping list ")
        viewModel.onDescriptionChange(" - milk\n - bread ")
        viewModel.save()
        assertFalse(viewModel.uiState.isSaved)
        runCurrent()

        assertTrue(viewModel.uiState.isSaved)
        assertEquals(listOf("Shopping list" to " - milk\n - bread "), savedNotes())
    }

    @Test
    fun add_withoutDescription_savesEmptyDescription() = runTest {
        val viewModel = editorForNewNote()

        viewModel.onTitleChange("Milk")
        viewModel.save()
        runCurrent()

        assertEquals(listOf("Milk" to ""), savedNotes())
    }

    @Test
    fun noteIdArgumentWithoutANote_meansAdding() = runTest {
        val viewModel = editor(
            SavedStateHandle(mapOf(NoteEditorViewModel.NOTE_ID_ARG to NoteEditorViewModel.NO_NOTE_ID))
        )

        assertFalse(viewModel.uiState.isEditing)
        assertFalse(viewModel.uiState.isLoading)
    }

    @Test
    fun edit_loadsNoteAndUpdatesTheSameOne() = runTest {
        val id = repository.addNote("Milk", "2 litres")
        val viewModel = editorFor(id)
        assertTrue(viewModel.uiState.isLoading)
        runCurrent()
        assertEquals(
            NoteEditorUiState(isEditing = true, title = "Milk", description = "2 litres"),
            viewModel.uiState
        )

        viewModel.onTitleChange(" Oat milk ")
        viewModel.save()
        runCurrent()

        assertTrue(viewModel.uiState.isSaved)
        assertEquals(id, repository.observeNotes().first().single().id)
        assertEquals(listOf("Oat milk" to "2 litres"), savedNotes())
    }

    @Test
    fun blankTitle_isNotSavedAndKeepsText() = runTest {
        for (title in listOf("", "   ", "\n\t ")) {
            val viewModel = editorForNewNote()
            viewModel.onTitleChange(title)
            viewModel.onDescriptionChange("Details")
            assertFalse(viewModel.uiState.isTitleMissing)

            viewModel.save()
            runCurrent()

            assertEquals(
                NoteEditorUiState(
                    isEditing = false,
                    title = title,
                    description = "Details",
                    isTitleMissing = true
                ),
                viewModel.uiState
            )
        }
        assertEquals(emptyList<Pair<String, String>>(), savedNotes())
    }

    @Test
    fun blankTitle_doesNotChangeExistingNote() = runTest {
        val id = repository.addNote("Milk", "2 litres")
        val viewModel = editorFor(id)
        runCurrent()

        viewModel.onTitleChange("  ")
        viewModel.save()
        runCurrent()

        assertTrue(viewModel.uiState.isTitleMissing)
        assertEquals(listOf("Milk" to "2 litres"), savedNotes())
    }

    @Test
    fun titleError_clearsOnlyOnceTitleHasVisibleText() = runTest {
        val viewModel = editorForNewNote()
        viewModel.save()

        viewModel.onTitleChange(" ")
        assertTrue(viewModel.uiState.isTitleMissing)
        viewModel.onTitleChange(" M")
        assertFalse(viewModel.uiState.isTitleMissing)

        viewModel.save()
        runCurrent()
        assertEquals(listOf("M" to ""), savedNotes())
    }

    @Test
    fun repeatedSaveTaps_createOneNote() = runTest {
        val viewModel = editorForNewNote()
        viewModel.onTitleChange("Milk")

        viewModel.save()
        viewModel.save()
        runCurrent()
        viewModel.save()
        runCurrent()

        assertEquals(listOf("Milk" to ""), savedNotes())
    }

    @Test
    fun failedSave_reportsOnceKeepsTextAndCanBeRetried() = runTest {
        val viewModel = editorForNewNote()
        val failures = collectSaveFailures(viewModel)
        viewModel.onTitleChange("Milk")
        viewModel.onDescriptionChange("2 litres")
        repository.saveError = IOException("disk")

        viewModel.save()
        runCurrent()
        assertEquals(1, failures.size)
        assertEquals(
            NoteEditorUiState(isEditing = false, title = "Milk", description = "2 litres"),
            viewModel.uiState
        )

        repository.saveError = null
        viewModel.save()
        runCurrent()
        assertTrue(viewModel.uiState.isSaved)
        assertEquals(1, failures.size)
        assertEquals(listOf("Milk" to "2 litres"), savedNotes())
    }

    @Test
    fun updatingNoteThatNoLongerExists_isReportedAsFailedSave() = runTest {
        val id = repository.addNote("Milk", "")
        val viewModel = editorFor(id)
        val failures = collectSaveFailures(viewModel)
        repository.deleteNote(id)

        viewModel.save()
        runCurrent()

        assertEquals(1, failures.size)
        assertFalse(viewModel.uiState.isSaved)
        assertEquals("Milk", viewModel.uiState.title)
    }

    @Test
    fun failedLoad_cannotBeSavedAndCanBeRetried() = runTest {
        val id = repository.addNote("Milk", "2 litres")
        repository.readError = IOException("disk")
        val viewModel = editorFor(id)
        runCurrent()
        assertTrue(viewModel.uiState.isLoadFailed)

        viewModel.save()
        runCurrent()
        assertFalse(viewModel.uiState.isTitleMissing)

        repository.readError = null
        viewModel.loadNote()
        runCurrent()
        assertEquals(
            NoteEditorUiState(isEditing = true, title = "Milk", description = "2 litres"),
            viewModel.uiState
        )
    }

    @Test
    fun missingNote_showsLoadFailed() = runTest {
        val viewModel = editorFor(99)
        runCurrent()

        assertTrue(viewModel.uiState.isLoadFailed)
    }

    @Test
    fun draft_isRestoredAndNotReplacedByStoredNote() = runTest {
        val id = repository.addNote("Milk", "2 litres")
        val savedState = SavedStateHandle(mapOf(NoteEditorViewModel.NOTE_ID_ARG to id))
        val before = editor(savedState)
        runCurrent()
        before.onTitleChange("Oat milk")
        before.onDescriptionChange("1 litre")

        val restored = editor(savedState)
        runCurrent()

        assertEquals("Oat milk", restored.uiState.title)
        assertEquals("1 litre", restored.uiState.description)
        assertEquals(listOf(Note(id, "Milk", "2 litres", 1)), repository.observeNotes().first())
    }

    private fun editor(savedState: SavedStateHandle) = NoteEditorViewModel(repository, savedState)

    private fun editorForNewNote() = editor(SavedStateHandle())

    private fun editorFor(id: Long) =
        editor(SavedStateHandle(mapOf(NoteEditorViewModel.NOTE_ID_ARG to id)))

    private fun TestScope.collectSaveFailures(viewModel: NoteEditorViewModel): List<Unit> {
        val failures = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.saveFailures.toList(failures) }
        runCurrent()
        return failures
    }

    private suspend fun savedNotes() =
        repository.observeNotes().first().map { it.title to it.description }
}
