package com.example.jotlist.di

import com.example.jotlist.data.RoomNoteRepository
import com.example.jotlist.domain.repository.NoteRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindNoteRepository(repository: RoomNoteRepository): NoteRepository
}
