package com.timeshtamp.core.storage

import android.net.Uri
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.stamp.BitmapUtils
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoCatalogSyncService @Inject constructor(
    private val timeshtampMediaQuery: TimeshtampMediaQuery,
    private val folderAccess: TimeshtampFolderAccess,
    private val photoRepository: PhotoRepository,
    private val albumRepository: AlbumRepository,
    private val mediaStoreStorage: MediaStoreStorage,
) {
    suspend fun sync(): SyncResult {
        albumRepository.ensureDefaultAlbum()
        val existingByStampedPath = photoRepository.getAllPhotos()
            .associateBy { it.stampedRelativePath }
            .toMutableMap()

        val catalog = buildCatalogIndex()
        val stampedEntries = catalog.values.filter { it.isStamped }.sortedBy { it.relativePath }
        val usedOriginalPaths = mutableSetOf<String>()
        var imported = 0
        var updated = 0
        var skipped = 0
        var errors = 0

        for (stamped in stampedEntries) {
            val original = StampedOriginalMatcher.findOriginal(
                stamped = stamped,
                allByRelativePath = catalog,
                usedOriginalPaths = usedOriginalPaths,
            )
            if (original == null) {
                errors++
                continue
            }
            usedOriginalPaths += original.relativePath

            val albumId = resolveAlbumId(stamped.relativePath)
            val existing = existingByStampedPath[stamped.relativePath]
            if (existing != null) {
                if (urisChanged(existing, stamped, original)) {
                    photoRepository.save(
                        existing.copy(
                            originalRelativePath = original.relativePath,
                            stampedRelativePath = stamped.relativePath,
                            originalContentUri = original.contentUri,
                            stampedContentUri = stamped.contentUri,
                        ),
                    )
                    updated++
                } else {
                    skipped++
                }
                continue
            }

            val record = PhotoRecord(
                id = UUID.randomUUID().toString(),
                originalRelativePath = original.relativePath,
                stampedRelativePath = stamped.relativePath,
                originalContentUri = original.contentUri,
                stampedContentUri = stamped.contentUri,
                appliedTimestampMs = resolveAppliedTimestampMs(stamped, original),
                source = PhotoSource.IMPORT,
                createdAtMs = System.currentTimeMillis(),
                capturedAtMs = readCapturedAtMs(original),
                albumId = albumId,
            )
            photoRepository.save(record)
            existingByStampedPath[stamped.relativePath] = record
            imported++
        }

        return SyncResult(imported = imported, updated = updated, skipped = skipped, errors = errors)
    }

    private suspend fun buildCatalogIndex(): Map<String, CatalogFileRef> {
        val merged = linkedMapOf<String, CatalogFileRef>()
        timeshtampMediaQuery.queryAll().forEach { merged[it.relativePath] = it }
        folderAccess.listImages().forEach { entry ->
            merged.putIfAbsent(entry.relativePath, entry)
        }
        return merged
    }

    private suspend fun resolveAlbumId(stampedRelativePath: String): String {
        val slug = StampedOriginalMatcher.extractAlbumSlug(stampedRelativePath)
        if (slug.isBlank()) return AlbumDefaults.ID
        return albumRepository.getAlbumBySlug(slug)?.id ?: AlbumDefaults.ID
    }

    private fun urisChanged(
        existing: PhotoRecord,
        stamped: CatalogFileRef,
        original: CatalogFileRef,
    ): Boolean =
        existing.stampedContentUri != stamped.contentUri ||
            existing.originalContentUri != original.contentUri ||
            existing.stampedRelativePath != stamped.relativePath ||
            existing.originalRelativePath != original.relativePath

    private suspend fun resolveAppliedTimestampMs(stamped: CatalogFileRef, original: CatalogFileRef): Long {
        stamped.dateTakenMs?.takeIf { it > 0L }?.let { return it }
        readCapturedAtMs(original)?.let { return it }
        if (stamped.dateModifiedSec > 0L) return stamped.dateModifiedSec * 1000L
        return System.currentTimeMillis()
    }

    private suspend fun readCapturedAtMs(original: CatalogFileRef): Long? =
        runCatching {
            mediaStoreStorage.openInputStream(Uri.parse(original.contentUri)).use { input ->
                BitmapUtils.readExifDateTimeMs(input.readBytes())
            }
        }.getOrNull()
}
