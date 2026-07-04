package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.net.Uri
import com.timeshtamp.core.domain.BatchItemResult
import com.timeshtamp.core.domain.BatchResult
import com.timeshtamp.core.domain.BatchValidator
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.RegenerateProgress
import com.timeshtamp.core.domain.RegenerateResult
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampAppearanceMerger
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.stamp.BitmapUtils
import com.timeshtamp.core.stamp.StampRenderer
import com.timeshtamp.core.storage.prefs.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class StampRequest(
    val sourceUri: Uri? = null,
    val sourceBytes: ByteArray? = null,
    val dateTime: LocalDateTime,
    val source: PhotoSource,
    val originalDir: String = StoragePaths.ORIGINALS,
    val stampedDir: String = StoragePaths.STAMPED,
    val displayName: String? = null,
)

@Singleton
class PhotoProcessingService @Inject constructor(
    private val mediaStoreStorage: MediaStoreStorage,
    private val photoRepository: PhotoRepository,
    private val visibilityManager: StorageVisibilityManager,
    private val settingsRepository: SettingsRepository,
) {
    suspend fun processSingle(request: StampRequest): PhotoRecord {
        val settings = settingsRepository.settings.first()
        visibilityManager.apply(settings)

        val originalBytes = when {
            request.sourceBytes != null -> request.sourceBytes
            request.sourceUri != null -> mediaStoreStorage.openInputStream(request.sourceUri).readBytes()
            else -> throw IllegalArgumentException("No image source")
        }

        val displayBase = request.displayName ?: "${UUID.randomUUID()}.jpg"
        val originalName = "orig_$displayBase"
        val stampedName = request.displayName ?: "ts_${UUID.randomUUID()}.jpg"

        val originalSaved = mediaStoreStorage.saveBytes(
            bytes = originalBytes,
            relativeDir = request.originalDir,
            displayName = originalName,
        )

        val bitmap = when {
            request.sourceBytes != null -> BitmapUtils.decodeWithExifRotation(request.sourceBytes)
            request.sourceUri != null -> mediaStoreStorage.openInputStream(request.sourceUri).use {
                BitmapUtils.decodeWithExifRotation(it)
            }
            else -> throw IllegalArgumentException("No image source")
        }
        val stampedBitmap = StampRenderer.render(bitmap, request.dateTime, settings.appearance)
        if (stampedBitmap != bitmap) bitmap.recycle()

        val stampedBytes = BitmapUtils.compressJpeg(stampedBitmap)
        stampedBitmap.recycle()

        val stampedSaved = mediaStoreStorage.saveBytes(
            bytes = stampedBytes,
            relativeDir = request.stampedDir,
            displayName = stampedName,
        )

        val record = PhotoRecord(
            id = UUID.randomUUID().toString(),
            originalRelativePath = originalSaved.relativePath,
            stampedRelativePath = stampedSaved.relativePath,
            originalContentUri = originalSaved.uri.toString(),
            stampedContentUri = stampedSaved.uri.toString(),
            appliedTimestampMs = TimeAdvance.toEpochMillis(request.dateTime),
            source = request.source,
            createdAtMs = System.currentTimeMillis(),
            stampAppearance = settings.appearance,
        )
        photoRepository.save(record)
        return record
    }

    suspend fun restamp(
        photoId: String,
        newDateTime: LocalDateTime,
        appearance: StampAppearance? = null,
    ): PhotoRecord {
        val existing = photoRepository.getPhoto(photoId)
            ?: throw IllegalArgumentException("Photo not found")
        val originalUri = Uri.parse(existing.originalContentUri)
        val settings = settingsRepository.settings.first()
        val renderAppearance = resolveAppearance(existing.stampAppearance, settings, appearance)

        mediaStoreStorage.openInputStream(originalUri).use { input ->
            val bitmap = BitmapUtils.decodeWithExifRotation(input)
            val stamped = StampRenderer.render(bitmap, newDateTime, renderAppearance)
            if (stamped != bitmap) bitmap.recycle()
            val bytes = BitmapUtils.compressJpeg(stamped)
            stamped.recycle()

            mediaStoreStorage.delete(Uri.parse(existing.stampedContentUri))
            val stampedSaved = mediaStoreStorage.saveBytes(
                bytes = bytes,
                relativeDir = StoragePaths.STAMPED,
                displayName = existing.stampedRelativePath.substringAfterLast('/'),
            )

            val updated = existing.copy(
                stampedContentUri = stampedSaved.uri.toString(),
                stampedRelativePath = stampedSaved.relativePath,
                appliedTimestampMs = TimeAdvance.toEpochMillis(newDateTime),
                stampAppearance = renderAppearance,
            )
            photoRepository.save(updated)
            return updated
        }
    }

    suspend fun deletePhoto(photoId: String) {
        val photo = photoRepository.getPhoto(photoId) ?: return
        runCatching { mediaStoreStorage.delete(Uri.parse(photo.originalContentUri)) }
        runCatching { mediaStoreStorage.delete(Uri.parse(photo.stampedContentUri)) }
        photoRepository.delete(photoId)
    }

    suspend fun processBatch(
        uris: List<Uri>,
        baseDateTime: LocalDateTime,
        source: PhotoSource,
        onProgress: (Int, Int, BatchItemResult) -> Unit = { _, _, _ -> },
    ): BatchResult {
        val settings = settingsRepository.settings.first()
        val (ok, error) = BatchValidator.validate(uris.size, uris.size)
        if (!ok) return BatchResult(aborted = true, abortReason = error)

        visibilityManager.apply(settings)
        var current = if (settings.randomizeSeconds) {
            TimeAdvance.randomizeSeconds(baseDateTime)
        } else {
            baseDateTime
        }

        val items = mutableListOf<BatchItemResult>()
        var seq = 1
        uris.forEachIndexed { index, uri ->
            val item = BatchItemResult(
                sourceUri = uri.toString(),
                timestampMs = TimeAdvance.toEpochMillis(current),
            )
            try {
                val record = processSingle(
                    StampRequest(
                        sourceUri = uri,
                        dateTime = current,
                        source = source,
                        originalDir = StoragePaths.IMPORTED_ORIGINALS,
                        displayName = "%02d.jpg".format(seq++),
                    ),
                )
                items.add(
                    item.copy(
                        success = true,
                        outputPath = record.stampedRelativePath,
                    ),
                )
            } catch (ex: Exception) {
                items.add(item.copy(error = ex.message ?: "Ошибка обработки"))
            }
            onProgress(index + 1, uris.size, items.last())
            if (index < uris.lastIndex) {
                current = TimeAdvance.advance(
                    current = current,
                    minSeconds = settings.offsetMinSeconds,
                    maxSeconds = settings.offsetMaxSeconds,
                    randomizeSeconds = settings.randomizeSeconds,
                )
            }
        }

        return BatchResult(
            items = items,
            outputDir = StoragePaths.STAMPED,
        )
    }

    suspend fun decodeBitmap(uri: Uri): Bitmap {
        return mediaStoreStorage.openInputStream(uri).use { BitmapUtils.decodeWithExifRotation(it) }
    }

    suspend fun regenerateAllStamps(
        shouldContinue: () -> Boolean = { true },
        onProgress: (RegenerateProgress) -> Unit = {},
    ): RegenerateResult {
        val photos = photoRepository.getAllPhotos()
        val settings = settingsRepository.settings.first()
        visibilityManager.apply(settings)

        var successCount = 0
        var failureCount = 0
        var cancelled = false

        for ((index, photo) in photos.withIndex()) {
            if (!shouldContinue()) {
                cancelled = true
                break
            }
            try {
                val dateTime = TimeAdvance.fromEpochMillis(photo.appliedTimestampMs)
                restamp(photo.id, dateTime, settings.appearance)
                successCount++
            } catch (_: Exception) {
                failureCount++
            }
            onProgress(RegenerateProgress(current = index + 1, total = photos.size, photoId = photo.id))
        }

        return RegenerateResult(
            total = photos.size,
            successCount = successCount,
            failureCount = failureCount,
            cancelled = cancelled,
        )
    }

    private fun resolveAppearance(
        stored: StampAppearance?,
        settings: StampSettings,
        override: StampAppearance?,
    ): StampAppearance {
        val base = override ?: stored
        return StampAppearanceMerger.forRender(base, settings.appearance)
    }
}
