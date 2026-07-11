package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.storage.db.PhotoDao
import com.timeshtamp.core.storage.db.sortPhotos
import com.timeshtamp.core.storage.db.toEntity
import com.timeshtamp.core.storage.db.toRecord
import com.timeshtamp.core.storage.prefs.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class PhotoRepository @Inject constructor(
    private val photoDao: PhotoDao,
    private val settingsRepository: SettingsRepository,
) {
    fun observePhotos(): Flow<List<PhotoRecord>> =
        photoDao.observeAll().map { list -> list.map { it.toRecord() } }

    fun observePhotosInAlbum(albumId: String): Flow<List<PhotoRecord>> =
        combine(
            photoDao.observeByAlbum(albumId).map { list -> list.map { it.toRecord() } },
            settingsRepository.gallerySortMode,
        ) { photos, sortMode ->
            sortPhotos(photos, sortMode)
        }

    suspend fun getPhoto(id: String): PhotoRecord? =
        photoDao.getById(id)?.toRecord()

    suspend fun getByStampedRelativePath(path: String): PhotoRecord? =
        photoDao.getByStampedRelativePath(path)?.toRecord()

    suspend fun getAllPhotos(): List<PhotoRecord> =
        photoDao.getAll().map { it.toRecord() }

    suspend fun getPhotosInAlbum(albumId: String, sortMode: GallerySortMode): List<PhotoRecord> {
        val photos = photoDao.getByAlbum(albumId).map { it.toRecord() }
        return sortPhotos(photos, sortMode)
    }

    suspend fun save(record: PhotoRecord) {
        photoDao.upsert(record.toEntity())
    }

    suspend fun delete(id: String) {
        photoDao.deleteById(id)
    }

    suspend fun deleteByAlbum(albumId: String) {
        photoDao.deleteByAlbum(albumId)
    }
}
