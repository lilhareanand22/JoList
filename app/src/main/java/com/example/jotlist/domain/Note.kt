package com.example.jotlist.domain

/** An id of 0 means the note has not been saved yet. */
data class Note(
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    /** Optional. Empty when the user skips it. */
    val notes: String = ""
)
