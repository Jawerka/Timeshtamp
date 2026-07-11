package com.timeshtamp.core.storage.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.timeshtamp.core.domain.Album
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val createdAtMs: Long,
)

fun AlbumEntity.toAlbum(): Album = Album(
    id = id,
    name = name,
    slug = slug,
    createdAtMs = createdAtMs,
)

fun Album.toEntity(): AlbumEntity = AlbumEntity(
    id = id,
    name = name,
    slug = slug,
    createdAtMs = createdAtMs,
)

@Dao
interface AlbumDao {
    @Query("SELECT * FROM albums ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<AlbumEntity>

    @Query("SELECT * FROM albums WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AlbumEntity?

    @Query("SELECT * FROM albums WHERE slug = :slug LIMIT 1")
    suspend fun getBySlug(slug: String): AlbumEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AlbumEntity)

    @Query("DELETE FROM albums WHERE id = :id")
    suspend fun deleteById(id: String)
}
