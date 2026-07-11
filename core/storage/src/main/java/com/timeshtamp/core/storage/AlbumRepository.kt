package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.storage.db.AlbumDao
import com.timeshtamp.core.storage.db.toAlbum
import com.timeshtamp.core.storage.db.toEntity
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AlbumRepository @Inject constructor(
    private val albumDao: AlbumDao,
) {
    fun observeAlbums(): Flow<List<Album>> =
        albumDao.observeAll().map { list -> list.map { it.toAlbum() } }

    suspend fun getAlbum(id: String): Album? =
        albumDao.getById(id)?.toAlbum()

    suspend fun getAlbumBySlug(slug: String): Album? =
        albumDao.getBySlug(slug)?.toAlbum()

    suspend fun ensureDefaultAlbum(): Album {
        val existing = albumDao.getById(AlbumDefaults.ID)
        if (existing != null) return existing.toAlbum()
        val album = Album(
            id = AlbumDefaults.ID,
            name = AlbumDefaults.NAME,
            slug = AlbumDefaults.SLUG,
            createdAtMs = System.currentTimeMillis(),
        )
        albumDao.upsert(album.toEntity())
        return album
    }

    suspend fun createAlbum(name: String): Album {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Album name required" }
        val id = UUID.randomUUID().toString()
        val album = Album(
            id = id,
            name = trimmed,
            slug = "album_${id.replace("-", "").take(12)}",
            createdAtMs = System.currentTimeMillis(),
        )
        albumDao.upsert(album.toEntity())
        return album
    }

    suspend fun renameAlbum(id: String, newName: String) {
        if (id == AlbumDefaults.ID) return
        val trimmed = newName.trim()
        require(trimmed.isNotEmpty()) { "Album name required" }
        val existing = albumDao.getById(id) ?: return
        albumDao.upsert(existing.copy(name = trimmed))
    }

    suspend fun deleteAlbum(id: String) {
        if (id == AlbumDefaults.ID) return
        albumDao.deleteById(id)
    }
}
