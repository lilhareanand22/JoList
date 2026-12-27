package com.example.jotlist.data

/** Supplies the current time, so tests can control it. java.time.Clock needs API 26. */
fun interface Clock {
    fun nowMillis(): Long
}
