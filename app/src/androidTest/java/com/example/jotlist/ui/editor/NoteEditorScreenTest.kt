package com.example.jotlist.ui.editor

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jotlist.R
import com.example.jotlist.data.NoteDatabase
import com.example.jotlist.data.RoomNoteRepository
import com.example.jotlist.domain.repository.NoteRepository
import com.example.jotlist.ui.theme.JotListTheme
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the screen with its real ViewModel and an in-memory database. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class NoteEditorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: NoteDatabase
    private lateinit var repository: NoteRepository
    private var closed = 0

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java).build()
        repository = RoomNoteRepository(database.noteDao()) { 0 }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun add_savesNoteAndCloses() {
        show()
        composeRule.onNodeWithText(string(R.string.add_note)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.update)).assertDoesNotExist()

        composeRule.onNodeWithText(string(R.string.title)).performTextInput("Milk")
        composeRule.onNodeWithText(string(R.string.description)).performTextInput("2 litres")
        press(R.string.save)

        composeRule.waitUntil(TIMEOUT) { closed == 1 }
        assertEquals(listOf("Milk" to "2 litres"), savedNotes())
    }

    @Test
    fun edit_isPrefilledAndUpdatesNote() {
        val id = runBlocking { repository.addNote("Milk", "2 litres") }
        show(id)
        composeRule.waitUntilExactlyOneExists(hasText("Milk"), TIMEOUT)
        composeRule.onNodeWithText(string(R.string.edit_note)).assertIsDisplayed()
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.save)).assertDoesNotExist()

        composeRule.onNodeWithText("Milk").performTextReplacement("Oat milk")
        press(R.string.update)

        composeRule.waitUntil(TIMEOUT) { closed == 1 }
        assertEquals(listOf("Oat milk" to "2 litres"), savedNotes())
    }

    @Test
    fun missingTitle_showsErrorUntilTitleIsEntered() {
        show()
        composeRule.onNodeWithText(string(R.string.description)).performTextInput("2 litres")
        composeRule.onNodeWithText(string(R.string.title_required)).assertDoesNotExist()

        press(R.string.save)

        composeRule.onNodeWithText(string(R.string.title_required), useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()
        assertEquals(0, closed)
        assertEquals(emptyList<Pair<String, String>>(), savedNotes())

        composeRule.onNodeWithText(string(R.string.title)).performTextInput("Milk")
        composeRule.onNodeWithText(string(R.string.title_required), useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun back_closesWithoutSaving() {
        show()
        composeRule.onNodeWithText(string(R.string.title)).performTextInput("Milk")

        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()

        composeRule.runOnIdle { assertEquals(1, closed) }
        assertEquals(emptyList<Pair<String, String>>(), savedNotes())
    }

    @Test
    fun failedSave_showsMessageAndKeepsText() {
        show(
            repository = object : NoteRepository by repository {
                override suspend fun addNote(title: String, description: String): Long =
                    throw IOException("disk")
            }
        )
        composeRule.onNodeWithText(string(R.string.title)).performTextInput("Milk")

        press(R.string.save)

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.save_note_failed)), TIMEOUT)
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.save)).assertIsDisplayed()
        assertEquals(0, closed)
    }

    @Test
    fun noteThatCannotBeRead_showsTryAgainInsteadOfFields() {
        show(noteId = 1)
        val message = hasText(string(R.string.load_note_failed))
        composeRule.waitUntilExactlyOneExists(message, TIMEOUT)
        composeRule.onNodeWithText(string(R.string.title)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.update)).assertDoesNotExist()

        // The first note gets id 1, so trying again now finds it.
        runBlocking { repository.addNote("Milk", "") }
        composeRule.onNodeWithText(string(R.string.try_again)).performClick()

        composeRule.waitUntilExactlyOneExists(hasText("Milk"), TIMEOUT)
        composeRule.onNodeWithText(string(R.string.update)).assertIsDisplayed()
    }

    /** Presses without a touch, which can miss while the opening keyboard moves the button. */
    private fun press(@StringRes button: Int) {
        composeRule.onNodeWithText(string(button)).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun show(noteId: Long? = null, repository: NoteRepository = this.repository) {
        val savedState = SavedStateHandle()
        if (noteId != null) savedState[NoteEditorViewModel.NOTE_ID_ARG] = noteId
        val viewModel = NoteEditorViewModel(repository, savedState)
        composeRule.setContent {
            JotListTheme { NoteEditorScreen(onClose = { closed++ }, viewModel = viewModel) }
        }
    }

    private fun savedNotes() =
        runBlocking { repository.observeNotes().first().map { it.title to it.description } }

    private fun string(@StringRes id: Int) = context.getString(id)

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
