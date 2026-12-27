package com.example.jotlist.data

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Uses its own database file, so it never touches the app's real notes. */
@RunWith(AndroidJUnit4::class)
class NotePersistenceTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(TEST_DATABASE)
    }

    @Test
    fun notesAndDeletionsSurviveReopeningTheDatabase() = runBlocking {
        val kept = listOf(NoteEntity(2, "Second", "Details", 20), NoteEntity(1, "First", "", 10))
        withDatabase { dao ->
            kept.forEach { dao.insert(it) }
            dao.insert(NoteEntity(3, "Deleted", "", 30))
            dao.deleteById(3)
        }

        withDatabase { dao -> assertEquals(kept, dao.observeAll().first()) }
    }

    private suspend fun withDatabase(block: suspend (NoteDao) -> Unit) {
        val database = Room.databaseBuilder(context, NoteDatabase::class.java, TEST_DATABASE).build()
        try {
            block(database.noteDao())
        } finally {
            database.close()
        }
    }

    private companion object {
        const val TEST_DATABASE = "persistence-test.db"
    }
}
