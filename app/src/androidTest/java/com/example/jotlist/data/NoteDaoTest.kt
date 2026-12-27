package com.example.jotlist.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteDaoTest {
    private lateinit var database: NoteDatabase
    private lateinit var dao: NoteDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java).build()
        dao = database.noteDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun insert_storesNoteUnderNewId() = runBlocking {
        val id = dao.insert(note("Milk", description = "2 litres", updatedAt = 5))

        assertEquals(NoteEntity(id, "Milk", "2 litres", 5), dao.getById(id))
    }

    @Test
    fun getById_unknownId_returnsNull() = runBlocking {
        assertNull(dao.getById(99))
    }

    @Test
    fun update_changesNoteWithoutAddingAnother() = runBlocking {
        val id = dao.insert(note("Milk", updatedAt = 1))

        val changed = dao.update(NoteEntity(id, "Bread", "Brown", 2))

        assertEquals(1, changed)
        assertEquals(listOf(NoteEntity(id, "Bread", "Brown", 2)), dao.observeAll().first())
    }

    @Test
    fun update_unknownId_changesNothing() = runBlocking {
        assertEquals(0, dao.update(NoteEntity(99, "Ghost", "", 1)))
        assertEquals(emptyList<NoteEntity>(), dao.observeAll().first())
    }

    @Test
    fun delete_leavesOtherNotesUnchanged() = runBlocking {
        val first = dao.insert(note("First", updatedAt = 1))
        val second = dao.insert(note("Second", updatedAt = 2))
        val third = dao.insert(note("Third", updatedAt = 3))

        dao.deleteById(second)

        assertEquals(
            listOf(NoteEntity(third, "Third", "", 3), NoteEntity(first, "First", "", 1)),
            dao.observeAll().first()
        )
    }

    @Test
    fun observeAll_sortsByUpdatedAtThenIdDescending() = runBlocking {
        dao.insert(note("Tie, older id", updatedAt = 2))
        dao.insert(note("Newest", updatedAt = 3))
        dao.insert(note("Tie, newer id", updatedAt = 2))
        dao.insert(note("Oldest", updatedAt = 1))

        assertEquals(
            listOf("Newest", "Tie, newer id", "Tie, older id", "Oldest"),
            dao.observeAll().first().map { it.title }
        )
    }

    @Test
    fun observeAll_emitsAgainAfterEachWrite() = runBlocking {
        val emissions = Channel<List<String>>(Channel.UNLIMITED)
        val collector = launch {
            dao.observeAll().collect { notes -> emissions.send(notes.map { it.title }) }
        }
        suspend fun next() = withTimeout(5_000) { emissions.receive() }

        assertEquals(emptyList<String>(), next())
        val id = dao.insert(note("Milk", updatedAt = 1))
        assertEquals(listOf("Milk"), next())
        dao.update(NoteEntity(id, "Bread", "", 2))
        assertEquals(listOf("Bread"), next())
        dao.deleteById(id)
        assertEquals(emptyList<String>(), next())

        collector.cancel()
    }

    private fun note(title: String, description: String = "", updatedAt: Long) =
        NoteEntity(title = title, description = description, updatedAt = updatedAt)
}
