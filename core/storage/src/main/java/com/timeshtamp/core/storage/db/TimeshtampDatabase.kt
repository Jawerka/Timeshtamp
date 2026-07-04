package com.timeshtamp.core.storage.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PhotoEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class TimeshtampDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
}
