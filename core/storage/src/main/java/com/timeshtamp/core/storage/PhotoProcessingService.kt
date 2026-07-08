package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.net.Uri
import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.BatchItemResult
import com.timeshtamp.core.domain.BatchResult
import com.timeshtamp.core.domain.BatchValidator
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.ProcessingError
import com.timeshtamp.core.domain.ProcessingException
import com.timeshtamp.core.domain.RegenerateProgress
import com.timeshtamp.core.domain.RegenerateResult
import com.timeshtamp.core.domain.SequenceFileName
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampAppearanceMerger
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.TimeAdvanceContext
import com.timeshtamp.core.domain.toProcessingError
import com.timeshtamp.core.domain.userMessage
import com.timeshtamp.core.stamp.BitmapUtils
import com.timeshtamp.core.stamp.CompressionResult
import com.timeshtamp.core.stamp.StampCompressionEncoder
import com.timeshtamp.core.stamp.StampRenderer
import com.timeshtamp.core.storage.prefs.SettingsRepository
import java.io.IOException
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

data class StampRequest(
    val sourceUri: Uri? = null,
    val sourceBytes: ByteArray? = null,
    val dateTime: LocalDateTime,
    val source: PhotoSource,
    val originalDir: String = StoragePaths.ORIGINALS,
    val stampedDir: String = StoragePaths.STAMPED,
    val displayName: String? = null,
    val albumId: String? = null,
)

data class CompressStampResult(
    val photo: PhotoRecord,
    val outputMegapixels: Float,
    val outputBytes: Int,
    val targetMet: Boolean,
)

data class CompressProgress(
    val current: Int,
    val total: Int,
)

data class BatchCompressResult(
    val successCount: Int,
    val failureCount: Int,
    val overLimitCount: Int = 0,
)

@Singleton
class PhotoProcessingService @Inject constructor(
    private val mediaStoreStorage: MediaStoreStorage,
    private val photoRepository: PhotoRepository,
    private val albumRepository: AlbumRepository,
    private val visibilityManager: StorageVisibilityManager,
    private val settingsRepository: SettingsRepository,
) {
    suspend fun processSingle(request: StampRequest): Result<PhotoRecord> {
        return try {
            Result.success(processSingleInternal(request))
        } catch (ex: OutOfMemoryError) {
            throw ex
        } catch (ex: ProcessingException) {
            Result.failure(ex)
        } catch (ex: IllegalArgumentException) {
            Result.failure(ProcessingException(ex.toProcessingError()))
        } catch (ex: IOException) {
            Result.failure(ProcessingException(ProcessingError.StorageFailed))
        } catch (ex: Exception) {
            Result.failure(ProcessingException(ProcessingError.Unknown(ex)))
        }
    }

    private suspend fun processSingleInternal(request: StampRequest): PhotoRecord {
        if (request.sourceBytes == null && request.sourceUri == null) {
            throw ProcessingException(ProcessingError.NoSource)
        }

        val settings = settingsRepository.settings.first()
        visibilityManager.ensureOriginalsHidden()
        visibilityManager.applyRootVisibility(settings)

        val originalBytes = when {
            request.sourceBytes != null -> request.sourceBytes
            request.sourceUri != null -> mediaStoreStorage.openInputStream(request.sourceUri).readBytes()
            else -> throw ProcessingException(ProcessingError.NoSource)
        }

        val capturedAtMs = BitmapUtils.readExifDateTimeMs(originalBytes)
        val albumId = request.albumId ?: AlbumDefaults.ID
        val album = albumRepository.getAlbum(albumId) ?: albumRepository.ensureDefaultAlbum()
        val originalDir = resolveOriginalsDir(album, request.source, request.originalDir)
        val stampedDir = if (request.stampedDir != StoragePaths.STAMPED) {
            request.stampedDir
        } else {
            StoragePaths.stampedDirForAlbum(album.slug)
        }

        val displayBase = request.displayName ?: "${UUID.randomUUID()}.jpg"
        val originalName = "orig_$displayBase"
        val stampedName = request.displayName ?: "ts_${UUID.randomUUID()}.jpg"

        val originalSaved = try {
            mediaStoreStorage.saveBytes(
                bytes = originalBytes,
                relativeDir = originalDir,
                displayName = originalName,
            )
        } catch (_: Exception) {
            throw ProcessingException(ProcessingError.StorageFailed)
        }

        try {
            val bitmap = try {
                BitmapUtils.decodeWithExifRotation(originalBytes)
            } catch (ex: ProcessingException) {
                throw ex
            } catch (_: IllegalArgumentException) {
                throw ProcessingException(ProcessingError.DecodeFailed)
            }

            val stampedBitmap = StampRenderer.render(bitmap, request.dateTime, settings.appearance)
            if (stampedBitmap != bitmap) bitmap.recycle()

            val encoded = try {
                encodeStampedBitmap(
                    stampedBitmap = stampedBitmap,
                    dateTime = request.dateTime,
                    syncExif = settings.syncExifDateTime,
                    compression = null,
                )
            } finally {
                stampedBitmap.recycle()
            }
            val stampedBytes = encoded.bytes

            val dateTakenMs = if (settings.syncExifDateTime) {
                TimeAdvance.toEpochMillis(request.dateTime)
            } else {
                null
            }

            val stampedSaved = try {
                mediaStoreStorage.saveBytes(
                    bytes = stampedBytes,
                    relativeDir = stampedDir,
                    displayName = stampedName,
                    dateTakenMs = dateTakenMs,
                )
            } catch (_: Exception) {
                throw ProcessingException(ProcessingError.StorageFailed)
            }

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
                capturedAtMs = capturedAtMs,
                albumId = album.id,
            )
            try {
                photoRepository.save(record)
            } catch (_: Exception) {
                runCatching { mediaStoreStorage.delete(stampedSaved.uri) }
                throw ProcessingException(ProcessingError.StorageFailed)
            }
            return record
        } catch (ex: Exception) {
            runCatching { mediaStoreStorage.delete(originalSaved.uri) }
            when (ex) {
                is ProcessingException -> throw ex
                is IllegalArgumentException -> throw ProcessingException(ProcessingError.DecodeFailed)
                else -> throw ex
            }
        }
    }

    suspend fun restamp(
        photoId: String,
        newDateTime: LocalDateTime,
        appearance: StampAppearance? = null,
    ): Result<PhotoRecord> {
        return try {
            Result.success(restampInternal(photoId, newDateTime, appearance))
        } catch (ex: OutOfMemoryError) {
            throw ex
        } catch (ex: ProcessingException) {
            Result.failure(ex)
        } catch (ex: IllegalArgumentException) {
            Result.failure(ProcessingException(ex.toProcessingError()))
        } catch (ex: IOException) {
            Result.failure(ProcessingException(ProcessingError.StorageFailed))
        } catch (ex: Exception) {
            Result.failure(ProcessingException(ProcessingError.Unknown(ex)))
        }
    }

    suspend fun compressStampedPhoto(photoId: String): Result<CompressStampResult> {
        return try {
            Result.success(compressStampedPhotoInternal(photoId))
        } catch (ex: OutOfMemoryError) {
            throw ex
        } catch (ex: ProcessingException) {
            Result.failure(ex)
        } catch (ex: IllegalArgumentException) {
            Result.failure(ProcessingException(ex.toProcessingError()))
        } catch (ex: IOException) {
            Result.failure(ProcessingException(ProcessingError.StorageFailed))
        } catch (ex: Exception) {
            Result.failure(ProcessingException(ProcessingError.Unknown(ex)))
        }
    }

    suspend fun compressStampedPhotos(
        photoIds: List<String>,
        shouldContinue: () -> Boolean = { true },
        onProgress: (CompressProgress) -> Unit = {},
    ): BatchCompressResult {
        var successCount = 0
        var failureCount = 0
        var overLimitCount = 0
        photoIds.forEachIndexed { index, photoId ->
            if (!shouldContinue()) return BatchCompressResult(
                successCount = successCount,
                failureCount = failureCount,
                overLimitCount = overLimitCount,
            )
            val outcome = compressStampedPhoto(photoId)
            if (outcome.isSuccess) {
                successCount++
                if (outcome.getOrNull()?.targetMet == false) {
                    overLimitCount++
                }
            } else {
                failureCount++
            }
            onProgress(CompressProgress(current = index + 1, total = photoIds.size))
        }
        return BatchCompressResult(
            successCount = successCount,
            failureCount = failureCount,
            overLimitCount = overLimitCount,
        )
    }

    private suspend fun compressStampedPhotoInternal(photoId: String): CompressStampResult {
        val existing = photoRepository.getPhoto(photoId)
            ?: throw ProcessingException(ProcessingError.NotFound)
        val settings = settingsRepository.settings.first()
        val dateTime = TimeAdvance.fromEpochMillis(existing.appliedTimestampMs)
        val renderAppearance = resolveAppearance(existing.stampAppearance, settings, null)
        val reencoded = reencodeStampedFromOriginal(
            existing = existing,
            dateTime = dateTime,
            renderAppearance = renderAppearance,
            settings = settings,
            applyCompression = true,
            stampCompressed = true,
        )
        val compression = reencoded.compression
            ?: throw ProcessingException(ProcessingError.Unknown(IllegalStateException("Compression result missing")))
        return CompressStampResult(
            photo = reencoded.photo,
            outputMegapixels = compression.outputMegapixels,
            outputBytes = compression.outputBytes,
            targetMet = compression.targetMet,
        )
    }

    private suspend fun restampInternal(
        photoId: String,
        newDateTime: LocalDateTime,
        appearance: StampAppearance?,
    ): PhotoRecord {
        val existing = photoRepository.getPhoto(photoId)
            ?: throw ProcessingException(ProcessingError.NotFound)
        val settings = settingsRepository.settings.first()
        val renderAppearance = resolveAppearance(existing.stampAppearance, settings, appearance)
        return reencodeStampedFromOriginal(
            existing = existing,
            dateTime = newDateTime,
            renderAppearance = renderAppearance,
            settings = settings,
            applyCompression = existing.stampCompressed,
            stampCompressed = existing.stampCompressed,
        ).photo
    }

    private suspend fun reencodeStampedFromOriginal(
        existing: PhotoRecord,
        dateTime: LocalDateTime,
        renderAppearance: StampAppearance,
        settings: StampSettings,
        applyCompression: Boolean,
        stampCompressed: Boolean,
    ): ReencodeResult {
        val originalUri = Uri.parse(existing.originalContentUri)
        val oldStampedUri = Uri.parse(existing.stampedContentUri)

        return mediaStoreStorage.openInputStream(originalUri).use { input ->
            val bitmap = try {
                BitmapUtils.decodeWithExifRotation(input)
            } catch (_: IllegalArgumentException) {
                throw ProcessingException(ProcessingError.DecodeFailed)
            }
            val stamped = StampRenderer.render(bitmap, dateTime, renderAppearance)
            if (stamped != bitmap) bitmap.recycle()
            try {
                val encoded = encodeStampedBitmap(
                    stampedBitmap = stamped,
                    dateTime = dateTime,
                    syncExif = settings.syncExifDateTime,
                    compression = if (applyCompression) settings.compression else null,
                )
                val dateTakenMs = if (settings.syncExifDateTime) {
                    TimeAdvance.toEpochMillis(dateTime)
                } else {
                    null
                }
                val stampedDir = existing.stampedRelativePath.substringBeforeLast('/')
                val stampedSaved = try {
                    mediaStoreStorage.saveBytes(
                        bytes = encoded.bytes,
                        relativeDir = stampedDir,
                        displayName = existing.stampedRelativePath.substringAfterLast('/'),
                        dateTakenMs = dateTakenMs,
                    )
                } catch (_: Exception) {
                    throw ProcessingException(ProcessingError.StorageFailed)
                }

                val updated = existing.copy(
                    stampedContentUri = stampedSaved.uri.toString(),
                    stampedRelativePath = stampedSaved.relativePath,
                    appliedTimestampMs = TimeAdvance.toEpochMillis(dateTime),
                    stampAppearance = renderAppearance,
                    stampCompressed = stampCompressed,
                )
                try {
                    photoRepository.save(updated)
                } catch (_: Exception) {
                    runCatching { mediaStoreStorage.delete(stampedSaved.uri) }
                    throw ProcessingException(ProcessingError.StorageFailed)
                }

                if (oldStampedUri.toString() != stampedSaved.uri.toString()) {
                    runCatching { mediaStoreStorage.delete(oldStampedUri) }
                }
                ReencodeResult(photo = updated, compression = encoded.compression)
            } finally {
                stamped.recycle()
            }
        }
    }

    private data class EncodedStamp(
        val bytes: ByteArray,
        val compression: CompressionResult?,
    )

    private data class ReencodeResult(
        val photo: PhotoRecord,
        val compression: CompressionResult?,
    )

    private fun encodeStampedBitmap(
        stampedBitmap: Bitmap,
        dateTime: LocalDateTime,
        syncExif: Boolean,
        compression: StampCompressionSettings?,
    ): EncodedStamp {
        val compressionResult = compression?.let { settings ->
            StampCompressionEncoder.compress(stampedBitmap, settings)
        }
        val rawJpeg = compressionResult?.jpegBytes ?: BitmapUtils.compressJpeg(stampedBitmap)
        val stampedBytes = prepareStampedJpegBytes(
            rawJpeg = rawJpeg,
            dateTime = dateTime,
            syncExif = syncExif,
        ).first
        return EncodedStamp(bytes = stampedBytes, compression = compressionResult)
    }

    suspend fun deletePhoto(photoId: String) {
        val photo = photoRepository.getPhoto(photoId) ?: return
        runCatching { mediaStoreStorage.delete(Uri.parse(photo.stampedContentUri)) }
        runCatching { mediaStoreStorage.delete(Uri.parse(photo.originalContentUri)) }
        photoRepository.delete(photoId)
    }

    suspend fun processBatch(
        uris: List<Uri>,
        baseDateTime: LocalDateTime,
        source: PhotoSource,
        albumId: String? = null,
        onProgress: (Int, Int, BatchItemResult) -> Unit = { _, _, _ -> },
    ): BatchResult {
        val settings = settingsRepository.settings.first()
        val (ok, error) = BatchValidator.validate(uris.size, uris.size)
        if (!ok) return BatchResult(aborted = true, abortReason = error)

        val resolvedAlbumId = albumId ?: AlbumDefaults.ID
        val album = albumRepository.getAlbum(resolvedAlbumId) ?: albumRepository.ensureDefaultAlbum()
        val originalDir = resolveOriginalsDir(album, source, StoragePaths.IMPORTED_ORIGINALS)
        val stampedDir = StoragePaths.stampedDirForAlbum(album.slug)
        val advanceContext = TimeAdvanceContext.from(settings)

        visibilityManager.ensureOriginalsHidden()
        visibilityManager.applyRootVisibility(settings)
        var current = baseDateTime

        val items = mutableListOf<BatchItemResult>()
        var seq = 1
        uris.forEachIndexed { index, uri ->
            val item = BatchItemResult(
                sourceUri = uri.toString(),
                timestampMs = TimeAdvance.toEpochMillis(current),
            )
            val outcome = processSingle(
                StampRequest(
                    sourceUri = uri,
                    dateTime = current,
                    source = source,
                    originalDir = originalDir,
                    stampedDir = stampedDir,
                    displayName = SequenceFileName.stampedName(seq++, "jpg"),
                    albumId = album.id,
                ),
            )
            items.add(
                outcome.fold(
                    onSuccess = { record ->
                        item.copy(success = true, outputPath = record.stampedRelativePath)
                    },
                    onFailure = { ex ->
                        item.copy(error = ex.toProcessingError().userMessage())
                    },
                ),
            )
            onProgress(index + 1, uris.size, items.last())
            if (index < uris.lastIndex) {
                current = TimeAdvance.advance(current, advanceContext)
            }
        }

        return BatchResult(
            items = items,
            outputDir = stampedDir,
        )
    }

    suspend fun regenerateAllStamps(
        shouldContinue: () -> Boolean = { true },
        onProgress: (RegenerateProgress) -> Unit = {},
    ): RegenerateResult {
        val photos = photoRepository.getAllPhotos()
        val settings = settingsRepository.settings.first()
        visibilityManager.ensureOriginalsHidden()
        visibilityManager.applyRootVisibility(settings)

        var successCount = 0
        var failureCount = 0
        var cancelled = false

        for ((index, photo) in photos.withIndex()) {
            if (!shouldContinue()) {
                cancelled = true
                break
            }
            val dateTime = TimeAdvance.fromEpochMillis(photo.appliedTimestampMs)
            val outcome = restamp(photo.id, dateTime, settings.appearance)
            if (outcome.isSuccess) {
                successCount++
            } else {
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

    private fun prepareStampedJpegBytes(
        rawJpeg: ByteArray,
        dateTime: LocalDateTime,
        syncExif: Boolean,
    ): Pair<ByteArray, Long?> {
        if (!syncExif) return rawJpeg to null
        val stampedMs = TimeAdvance.toEpochMillis(dateTime)
        return BitmapUtils.applyStampDateTimeExif(rawJpeg, dateTime) to stampedMs
    }

    private fun resolveOriginalsDir(
        album: Album,
        source: PhotoSource,
        requestedDir: String,
    ): String {
        if (album.slug.isBlank() && source == PhotoSource.IMPORT) {
            return StoragePaths.IMPORTED_ORIGINALS
        }
        if (requestedDir != StoragePaths.ORIGINALS && requestedDir != StoragePaths.IMPORTED_ORIGINALS) {
            return requestedDir
        }
        return StoragePaths.originalsDirForAlbum(album.slug)
    }
}
