package com.example.jotlist.ui.list

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.espresso.Espresso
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

/** Deletes through the real ViewModel and an in-memory database. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class NoteListDeleteTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: NoteDatabase
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java).build()
        repository = RoomNoteRepository(database.noteDao()) { 0 }
        runBlocking {
            repository.addNote("Milk", "")
            repository.addNote("Bread", "")
        }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun confirmingDelete_removesOnlyThatNote() {
        show(repository)
        askToDelete("Milk")

        composeRule.onNodeWithText(string(R.string.delete)).performClick()

        composeRule.waitUntilDoesNotExist(hasText("Milk"), TIMEOUT)
        composeRule.onNodeWithText("Bread").assertIsDisplayed()
        assertQuestionClosed()
        assertEquals(listOf("Bread"), savedTitles())
    }

    @Test
    fun cancel_keepsNote() {
        show(repository)
        askToDelete("Milk")

        composeRule.onNodeWithText(string(R.string.cancel)).performClick()

        assertQuestionClosed()
        assertEquals(listOf("Bread", "Milk"), savedTitles())
    }

    @Test
    fun dismissingWithBack_keepsNote() {
        show(repository)
        askToDelete("Milk")

        Espresso.pressBack()

        assertQuestionClosed()
        assertEquals(listOf("Bread", "Milk"), savedTitles())
    }

    @Test
    fun question_survivesRecreationAndStillDeletesTheChosenNote() {
        val restorationTester = StateRestorationTester(composeRule)
        val viewModel = NoteListViewModel(repository)
        restorationTester.setContent { Screen(viewModel) }
        composeRule.waitUntilExactlyOneExists(hasText("Milk"), TIMEOUT)
        askToDelete("Milk")

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(string(R.string.delete_note_question)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.delete)).performClick()
        composeRule.waitUntilDoesNotExist(hasText("Milk"), TIMEOUT)
        assertEquals(listOf("Bread"), savedTitles())
    }

    @Test
    fun failedDelete_showsMessageAndKeepsNote() {
        show(
            object : NoteRepository by repository {
                override suspend fun deleteNote(id: Long): Unit = throw IOException("disk")
            }
        )
        askToDelete("Milk")

        composeRule.onNodeWithText(string(R.string.delete)).performClick()

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.delete_note_failed)), TIMEOUT)
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        assertEquals(listOf("Bread", "Milk"), savedTitles())
    }

    private fun show(repository: NoteRepository) {
        val viewModel = NoteListViewModel(repository)
        composeRule.setContent { Screen(viewModel) }
        composeRule.waitUntilExactlyOneExists(hasText("Milk"), TIMEOUT)
    }

    @Composable
    private fun Screen(viewModel: NoteListViewModel) {
        JotListTheme {
            NoteListScreen(onAddNote = {}, onEditNote = {}, viewModel = viewModel)
        }
    }

    private fun askToDelete(title: String) {
        composeRule.onNodeWithContentDescription(string(R.string.delete_note_named, title))
            .performClick()
        composeRule.onNodeWithText(string(R.string.delete_note_question)).assertIsDisplayed()
    }

    private fun assertQuestionClosed() =
        composeRule.onNodeWithText(string(R.string.delete_note_question)).assertDoesNotExist()

    private fun savedTitles() = runBlocking { repository.observeNotes().first().map { it.title } }

    private fun string(@StringRes id: Int, vararg args: Any) = context.getString(id, *args)

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
