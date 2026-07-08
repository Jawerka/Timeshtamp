package com.timeshtamp.core.storage.di

import android.content.Context
import androidx.room.Room
import com.timeshtamp.core.storage.db.MIGRATION_1_2
import com.timeshtamp.core.storage.db.MIGRATION_2_3
import com.timeshtamp.core.storage.db.MIGRATION_3_4
import com.timeshtamp.core.storage.db.TimeshtampDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TimeshtampDatabase {
        return Room.databaseBuilder(
            context,
            TimeshtampDatabase::class.java,
            "timeshtamp.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
    }

    @Provides
    fun providePhotoDao(database: TimeshtampDatabase) = database.photoDao()

    @Provides
    fun provideAlbumDao(database: TimeshtampDatabase) = database.albumDao()
}
