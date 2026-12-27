package com.example.jotlist.di

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.jotlist.data.NoteDatabase
import com.example.jotlist.domain.repository.NoteRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RepositoryInjectionTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var repository: NoteRepository
    @Inject lateinit var database: NoteDatabase

    @Before
    fun setUp() = hiltRule.inject()

    @Test
    fun injectedRepository_savesAndReturnsNoteInMemory() = runBlocking {
        val id = repository.addNote("Milk", "2 litres")

        val note = repository.observeNotes().first().single()
        assertEquals(id, note.id)
        assertEquals("Milk", note.title)
        assertEquals("2 litres", note.description)
        assertNull("Hilt tests must not use a database file", database.openHelper.databaseName)
    }
}
