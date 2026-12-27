package com.example.jotlist.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.jotlist.domain.Note

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    // The default must match the one in MIGRATION_1_2.
    @ColumnInfo(defaultValue = "") val notes: String
)

fun NoteEntity.toNote() = Note(id, title, description, notes)

fun Note.toEntity() = NoteEntity(id, title, description, notes)
