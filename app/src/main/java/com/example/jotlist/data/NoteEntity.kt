package com.example.jotlist.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.jotlist.domain.Note

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String
)

fun NoteEntity.toNote() = Note(id, title, description)

fun Note.toEntity() = NoteEntity(id, title, description)
