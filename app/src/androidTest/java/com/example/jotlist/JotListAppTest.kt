package com.example.jotlist

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.jotlist.domain.repository.NoteRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Uses the whole app as a person would, on an empty in-memory database. */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class JotListAppTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        waitForText(string(R.string.no_notes_yet))
    }

    @Test
    fun addEditAndDeleteNotes() {
        addNote("Milk", "2 litres")
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()
        addNote("Bread")
        assertListed("Bread", above = "Milk")

        openForEditing("Milk")
        composeRule.onNodeWithText("Milk").performTextReplacement("Oat milk")
        press(R.string.update)
        waitForList("Oat milk")
        assertListed("Oat milk", above = "Bread")
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()

        tapIcon(string(R.string.delete_note_named, "Oat milk"))
        composeRule.onNodeWithText(string(R.string.delete_note_question)).assertIsDisplayed()
        press(R.string.delete)
        composeRule.waitUntilDoesNotExist(hasText("Oat milk"), TIMEOUT)
        composeRule.onNodeWithText("Bread").assertIsDisplayed()
        assertEquals(listOf("Bread" to ""), savedNotes())
    }

    @Test
    fun backButtonFromAdd_savesNothing() {
        tapIcon(string(R.string.add_note))
        type(R.string.title, "Milk")

        tapIcon(string(R.string.back))

        waitForText(string(R.string.no_notes_yet))
        assertEquals(emptyList<Pair<String, String>>(), savedNotes())
    }

    @Test
    fun systemBackFromEdit_keepsPreviousContent() {
        addNote("Milk", "2 litres")
        openForEditing("Milk")
        composeRule.onNodeWithText("Milk").performTextReplacement("Changed")

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForList("Milk")
        composeRule.onNodeWithText("Changed").assertDoesNotExist()
        assertEquals(listOf("Milk" to "2 litres"), savedNotes())
    }

    @Test
    fun textOnAddScreen_survivesRecreationAndCanBeSaved() {
        tapIcon(string(R.string.add_note))
        type(R.string.title, "Milk")
        type(R.string.description, "2 litres")

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()
        press(R.string.save)
        waitForList("Milk")
        assertEquals(listOf("Milk" to "2 litres"), savedNotes())
    }

    @Test
    fun textOnEditScreen_survivesRecreationInsteadOfBeingReloaded() {
        addNote("Milk", "2 litres")
        openForEditing("Milk")
        composeRule.onNodeWithText("Milk").performTextReplacement("Oat milk")

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("Oat milk").assertIsDisplayed()
        composeRule.onNodeWithText("2 litres").assertIsDisplayed()
        assertEquals(listOf("Milk" to "2 litres"), savedNotes())
    }

    @Test
    fun deleteQuestion_survivesRecreation() {
        addNote("Milk")
        tapIcon(string(R.string.delete_note_named, "Milk"))

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText(string(R.string.delete_note_question)).assertIsDisplayed()
        press(R.string.delete)
        waitForText(string(R.string.no_notes_yet))
        assertEquals(emptyList<Pair<String, String>>(), savedNotes())
    }

    private fun addNote(title: String, description: String = "") {
        tapIcon(string(R.string.add_note))
        type(R.string.title, title)
        if (description.isNotEmpty()) type(R.string.description, description)
        press(R.string.save)
        waitForList(title)
    }

    private fun openForEditing(title: String) {
        composeRule.onNodeWithText(title).performClick()
        waitForText(string(R.string.update))
    }

    private fun type(@StringRes label: Int, text: String) {
        waitForText(string(label))
        composeRule.onNodeWithText(string(label)).performTextInput(text)
    }

    /** Presses without a touch, which can miss while the opening keyboard moves the button. */
    private fun press(@StringRes button: Int) {
        composeRule.onNodeWithText(string(button)).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun tapIcon(description: String) {
        composeRule.onNodeWithContentDescription(description).performClick()
    }

    /** Waits until the list shows the note and the editor has gone. */
    private fun waitForList(title: String) {
        val editButton = hasContentDescription(string(R.string.edit_note_named, title))
        composeRule.waitUntilExactlyOneExists(editButton, TIMEOUT)
        composeRule.waitUntilDoesNotExist(hasContentDescription(string(R.string.back)), TIMEOUT)
    }

    private fun waitForText(text: String) =
        composeRule.waitUntilExactlyOneExists(hasText(text), TIMEOUT)

    private fun assertListed(title: String, above: String) {
        val upper = composeRule.onNodeWithText(title).getUnclippedBoundsInRoot()
        val lower = composeRule.onNodeWithText(above).getUnclippedBoundsInRoot()
        assertTrue("$title should be above $above", upper.bottom <= lower.top)
    }

    private fun savedNotes() =
        runBlocking { repository.observeNotes().first().map { it.title to it.description } }

    private fun string(@StringRes id: Int, vararg args: Any) =
        composeRule.activity.getString(id, *args)

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
