package com.example.jotlist.domain.model

data class Note(
    val id: Long,
    val title: String,
    /** Empty when the user did not enter one. */
    val description: String,
    /** When the note was last added or updated, in epoch milliseconds. */
    val updatedAt: Long
)
