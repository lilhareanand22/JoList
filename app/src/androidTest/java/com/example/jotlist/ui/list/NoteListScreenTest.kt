package com.example.jotlist.ui.list

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jotlist.R
import com.example.jotlist.domain.model.Note
import com.example.jotlist.ui.theme.JotListTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var uiState by mutableStateOf<NoteListUiState>(NoteListUiState.Loading)
    private var addTaps = 0
    private var retryTaps = 0
    private val editedIds = mutableListOf<Long>()

    private val milk = Note(1, "Milk", "2 litres", 1)
    private val bread = Note(2, "Bread", "", 2)

    @Test
    fun loading_doesNotSayThereAreNoNotes() {
        show(NoteListUiState.Loading)

        composeRule.onNodeWithText(string(R.string.no_notes_yet)).assertDoesNotExist()
    }

    @Test
    fun empty_showsMessageAndAddButton() {
        show(NoteListUiState.Empty)

        composeRule.onNodeWithText(string(R.string.no_notes_yet)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.add_note)).performClick()
        assertEquals(1, addTaps)
    }

    @Test
    fun error_showsMessageAndTryAgainInsteadOfNoNotes() {
        show(NoteListUiState.Error)

        composeRule.onNodeWithText(string(R.string.load_notes_failed)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.no_notes_yet)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.try_again)).performClick()
        assertEquals(1, retryTaps)
    }

    @Test
    fun content_showsTitlesAndDescriptions() {
        show(NoteListUiState.Content(listOf(bread, milk)))

        composeRule.onNodeWithText("Bread").assertIsDisplayed()
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()
    }

    @Test
    fun longDescription_isShortened() {
        val description = "A long description. ".repeat(50)
        show(NoteListUiState.Content(listOf(milk.copy(description = description))))

        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(description, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(2, layouts.single().lineCount)
        assertEquals(true, layouts.single().hasVisualOverflow)
    }

    @Test
    fun tappingNoteOrItsEditButton_opensThatNote() {
        show(NoteListUiState.Content(listOf(bread, milk)))

        composeRule.onNodeWithText("Milk").performClick()
        composeRule.onNodeWithContentDescription(string(R.string.edit_note_named, "Bread"))
            .performClick()

        assertEquals(listOf(milk.id, bread.id), editedIds)
    }

    @Test
    fun newNote_isVisibleAtTheTopOfALongList() {
        val notes = (50L downTo 1L).map { Note(it, "Note $it", "", it) }
        show(NoteListUiState.Content(notes))

        uiState = NoteListUiState.Content(listOf(Note(51, "Newest", "", 51)) + notes)

        composeRule.onNodeWithText("Newest").assertIsDisplayed()
    }

    private fun show(state: NoteListUiState) {
        uiState = state
        composeRule.setContent {
            JotListTheme {
                NoteListScreen(
                    uiState = uiState,
                    onAddNote = { addTaps++ },
                    onEditNote = { editedIds += it },
                    onDeleteNote = {},
                    onRetry = { retryTaps++ }
                )
            }
        }
    }

    private fun string(@StringRes id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)
}
