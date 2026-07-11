package com.timeshtamp.core.storage.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampAppearanceCodec
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey val id: String,
    val originalRelativePath: String,
    val stampedRelativePath: String,
    val originalContentUri: String,
    val stampedContentUri: String,
    val appliedTimestampMs: Long,
    val source: String,
    val createdAtMs: Long,
    val stampAppearance: String? = null,
    val capturedAtMs: Long? = null,
    val albumId: String? = null,
    val stampCompressed: Boolean = false,
)

fun PhotoEntity.toRecord(): PhotoRecord = PhotoRecord(
    id = id,
    originalRelativePath = originalRelativePath,
    stampedRelativePath = stampedRelativePath,
    originalContentUri = originalContentUri,
    stampedContentUri = stampedContentUri,
    appliedTimestampMs = appliedTimestampMs,
    source = PhotoSource.valueOf(source),
    createdAtMs = createdAtMs,
    stampAppearance = StampAppearanceCodec.decode(stampAppearance),
    capturedAtMs = capturedAtMs,
    albumId = albumId,
    stampCompressed = stampCompressed,
)

fun PhotoRecord.toEntity(): PhotoEntity = PhotoEntity(
    id = id,
    originalRelativePath = originalRelativePath,
    stampedRelativePath = stampedRelativePath,
    originalContentUri = originalContentUri,
    stampedContentUri = stampedContentUri,
    appliedTimestampMs = appliedTimestampMs,
    source = source.name,
    createdAtMs = createdAtMs,
    stampAppearance = stampAppearance?.let(StampAppearanceCodec::encode),
    capturedAtMs = capturedAtMs,
    albumId = albumId,
    stampCompressed = stampCompressed,
)

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos ORDER BY createdAtMs DESC")
    suspend fun getAll(): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE albumId = :albumId ORDER BY createdAtMs DESC")
    fun observeByAlbum(albumId: String): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE albumId = :albumId ORDER BY createdAtMs DESC")
    suspend fun getByAlbum(albumId: String): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotoEntity?

    @Query("SELECT * FROM photos WHERE stampedRelativePath = :path LIMIT 1")
    suspend fun getByStampedRelativePath(path: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PhotoEntity)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM photos WHERE albumId = :albumId")
    suspend fun deleteByAlbum(albumId: String)
}

fun sortPhotos(photos: List<PhotoRecord>, sortMode: GallerySortMode): List<PhotoRecord> {
    return when (sortMode) {
        GallerySortMode.ASSIGNED_DESC -> photos.sortedByDescending { it.appliedTimestampMs }
        GallerySortMode.ASSIGNED_ASC -> photos.sortedBy { it.appliedTimestampMs }
        GallerySortMode.CAPTURED_DESC -> photos.sortedByDescending { effectiveCapturedAt(it) }
        GallerySortMode.CAPTURED_ASC -> photos.sortedBy { effectiveCapturedAt(it) }
    }
}

private fun effectiveCapturedAt(photo: PhotoRecord): Long =
    photo.capturedAtMs ?: photo.createdAtMs
