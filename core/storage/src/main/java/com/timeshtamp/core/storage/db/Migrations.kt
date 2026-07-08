package com.timeshtamp.core.storage.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.timeshtamp.core.domain.AlbumDefaults

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN stampAppearance TEXT")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN capturedAtMs INTEGER")
        db.execSQL("ALTER TABLE photos ADD COLUMN albumId TEXT")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS albums (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                slug TEXT NOT NULL,
                createdAtMs INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        val now = System.currentTimeMillis()
        db.execSQL(
            "INSERT OR IGNORE INTO albums (id, name, slug, createdAtMs) VALUES (?, ?, ?, ?)",
            arrayOf(AlbumDefaults.ID, AlbumDefaults.NAME, AlbumDefaults.SLUG, now),
        )
        db.execSQL("UPDATE photos SET albumId = ? WHERE albumId IS NULL", arrayOf(AlbumDefaults.ID))
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE photos ADD COLUMN stampCompressed INTEGER NOT NULL DEFAULT 0",
        )
    }
}
