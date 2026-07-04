package com.timeshtamp.core.storage.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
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
)

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos ORDER BY createdAtMs DESC")
    suspend fun getAll(): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PhotoEntity)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun deleteById(id: String)
}
