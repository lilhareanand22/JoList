package com.example.jotlist.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Version 1 -> 2: adds the optional notes column and keeps the existing rows. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
    }
}
