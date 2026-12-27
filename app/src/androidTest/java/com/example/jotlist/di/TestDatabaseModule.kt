package com.example.jotlist.di

import android.content.Context
import androidx.room.Room
import com.example.jotlist.data.Clock
import com.example.jotlist.data.NoteDao
import com.example.jotlist.data.NoteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Gives every Hilt test an empty in-memory database instead of the app's real one. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun provideNoteDatabase(@ApplicationContext context: Context): NoteDatabase =
        Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java).build()

    @Provides
    fun provideNoteDao(database: NoteDatabase): NoteDao = database.noteDao()

    @Provides
    fun provideClock(): Clock = Clock { System.currentTimeMillis() }
}
