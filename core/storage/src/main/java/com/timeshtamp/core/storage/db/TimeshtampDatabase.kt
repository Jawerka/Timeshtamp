package com.timeshtamp.core.storage.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PhotoEntity::class, AlbumEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class TimeshtampDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun albumDao(): AlbumDao
}
