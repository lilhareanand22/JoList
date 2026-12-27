package com.example.jotlist.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.jotlist.domain.model.Note

/** A row in the notes table. The rest of the app uses [Note]. */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val updatedAt: Long
)

fun NoteEntity.toNote() =
    Note(id = id, title = title, description = description, updatedAt = updatedAt)
