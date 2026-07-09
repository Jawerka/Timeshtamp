package com.timeshtamp.core.storage

import android.net.Uri
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.SequenceFileName
import com.timeshtamp.core.storage.db.PhotoDao
import com.timeshtamp.core.storage.db.sortPhotos
import com.timeshtamp.core.storage.db.toEntity
import com.timeshtamp.core.storage.db.toRecord
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRenameService @Inject constructor(
    private val photoDao: PhotoDao,
    private val mediaStoreStorage: MediaStoreStorage,
) {
    suspend fun renameBySortOrder(
        photos: List<PhotoRecord>,
        sortMode: GallerySortMode,
        albumName: String,
        isDefaultAlbum: Boolean,
    ): Result<Int> {
        if (photos.isEmpty()) return Result.success(0)
        val ordered = sortPhotos(photos, sortMode)
        val albumPrefix = if (isDefaultAlbum) {
            null
        } else {
            SequenceFileName.sanitizeAlbumPrefix(albumName)
        }
        val tempSuffix = System.currentTimeMillis()

        try {
            val tempUpdates = ordered.mapIndexed { index, photo ->
                val ext = SequenceFileName.extensionFromFileName(
                    photo.stampedRelativePath.substringAfterLast('/'),
                )
                val tempStamped = "__tmp_${tempSuffix}_$index.$ext"
                val tempOriginal = "orig_$tempStamped"
                renamePair(photo, tempStamped, tempOriginal) to photo
            }

            tempUpdates.forEach { (updated, _) ->
                photoDao.upsert(updated.toEntity())
            }

            tempUpdates.forEachIndexed { index, (updated, _) ->
                val ext = SequenceFileName.extensionFromFileName(
                    updated.stampedRelativePath.substringAfterLast('/'),
                )
                val finalStamped = SequenceFileName.stampedName(index + 1, ext, albumPrefix)
                val finalOriginal = "orig_$finalStamped"
                val finalRecord = renamePair(updated, finalStamped, finalOriginal)
                photoDao.upsert(finalRecord.toEntity())
            }

            return Result.success(ordered.size)
        } catch (ex: Exception) {
            return Result.failure(ex)
        }
    }

    private fun renamePair(
        photo: PhotoRecord,
        newStampedName: String,
        newOriginalName: String,
    ): PhotoRecord {
        val stampedDir = photo.stampedRelativePath.substringBeforeLast('/')
        val originalDir = photo.originalRelativePath.substringBeforeLast('/')
        val stampedSaved = mediaStoreStorage.rename(
            uri = Uri.parse(photo.stampedContentUri),
            relativeDir = stampedDir,
            newDisplayName = newStampedName,
            dateTakenMs = photo.appliedTimestampMs,
        )
        val originalSaved = mediaStoreStorage.rename(
            uri = Uri.parse(photo.originalContentUri),
            relativeDir = originalDir,
            newDisplayName = newOriginalName,
        )
        return photo.copy(
            stampedRelativePath = stampedSaved.relativePath,
            stampedContentUri = stampedSaved.uri.toString(),
            originalRelativePath = originalSaved.relativePath,
            originalContentUri = originalSaved.uri.toString(),
        )
    }
}
