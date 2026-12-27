package com.example.jotlist.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jotlist.domain.model.Note
import com.example.jotlist.domain.repository.NoteRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomNoteRepositoryTest {
    private var now = 0L
    private lateinit var database: NoteDatabase
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java).build()
        repository = RoomNoteRepository(database.noteDao()) { now }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun addNote_setsUpdatedAtToNow() = runBlocking {
        now = 100
        val id = repository.addNote("Milk", "2 litres")

        assertEquals(Note(id, "Milk", "2 litres", 100), repository.getNote(id))
    }

    @Test
    fun updateNote_setsUpdatedAtToNowAndMovesNoteToTop() = runBlocking {
        now = 100
        val milk = repository.addNote("Milk", "")
        now = 200
        val bread = repository.addNote("Bread", "")
        now = 300
        repository.updateNote(milk, "Oat milk", "1 litre")

        assertEquals(
            listOf(Note(milk, "Oat milk", "1 litre", 300), Note(bread, "Bread", "", 200)),
            repository.observeNotes().first()
        )
    }

    @Test
    fun updateNote_unknownId_throws() {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { repository.updateNote(99, "Ghost", "") }
        }
    }

    @Test
    fun deleteNote_removesOnlyThatNote() = runBlocking {
        val milk = repository.addNote("Milk", "")
        repository.addNote("Bread", "")

        repository.deleteNote(milk)

        assertEquals(listOf("Bread"), repository.observeNotes().first().map { it.title })
    }
}
