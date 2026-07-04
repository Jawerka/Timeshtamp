package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.storage.db.PhotoDao
import com.timeshtamp.core.storage.db.toEntity
import com.timeshtamp.core.storage.db.toRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepository @Inject constructor(
    private val photoDao: PhotoDao,
) {
    fun observePhotos(): Flow<List<PhotoRecord>> =
        photoDao.observeAll().map { list -> list.map { it.toRecord() } }

    suspend fun getPhoto(id: String): PhotoRecord? =
        photoDao.getById(id)?.toRecord()

    suspend fun getAllPhotos(): List<PhotoRecord> =
        photoDao.getAll().map { it.toRecord() }

    suspend fun save(record: PhotoRecord) {
        photoDao.upsert(record.toEntity())
    }

    suspend fun delete(id: String) {
        photoDao.deleteById(id)
    }
}
