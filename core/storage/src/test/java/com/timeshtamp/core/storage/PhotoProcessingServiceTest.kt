package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.net.Uri
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.ProcessingError
import com.timeshtamp.core.domain.ProcessingException
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.toProcessingError
import com.timeshtamp.core.stamp.BitmapUtils
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import io.mockk.slot
import java.io.ByteArrayInputStream
import java.time.LocalDateTime
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class PhotoProcessingServiceTest {
    private val mediaStore = mockk<MediaStoreStorage>(relaxed = true)
    private val photoRepository = mockk<PhotoRepository>(relaxed = true)
    private val albumRepository = mockk<AlbumRepository>(relaxed = true)
    private val visibilityManager = mockk<StorageVisibilityManager>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private lateinit var service: PhotoProcessingService

    private val defaultAlbum = com.timeshtamp.core.domain.Album(
        id = com.timeshtamp.core.domain.AlbumDefaults.ID,
        name = com.timeshtamp.core.domain.AlbumDefaults.NAME,
        slug = com.timeshtamp.core.domain.AlbumDefaults.SLUG,
        createdAtMs = 1L,
    )

    private val jpegBytes = BitmapUtils.compressJpeg(
        Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888),
    )

    private val largeJpegBytes = BitmapUtils.compressJpeg(
        Bitmap.createBitmap(3000, 2000, Bitmap.Config.ARGB_8888),
    )

    private val samplePhoto = PhotoRecord(
        id = "photo-1",
        originalRelativePath = "DCIM/Timeshtamp/originals/orig_x.jpg",
        stampedRelativePath = "DCIM/Timeshtamp/stamped/x.jpg",
        originalContentUri = "content://media/original",
        stampedContentUri = "content://media/stamped",
        appliedTimestampMs = TimeAdvance.toEpochMillis(LocalDateTime.of(2026, 1, 2, 3, 4, 5)),
        source = PhotoSource.CAMERA,
        createdAtMs = 1L,
    )

    @Before
    fun setUp() {
        every { settingsRepository.settings } returns flowOf(StampSettings())
        coEvery { albumRepository.ensureDefaultAlbum() } returns defaultAlbum
        coEvery { albumRepository.getAlbum(any()) } returns defaultAlbum
        service = PhotoProcessingService(
            mediaStoreStorage = mediaStore,
            photoRepository = photoRepository,
            albumRepository = albumRepository,
            visibilityManager = visibilityManager,
            settingsRepository = settingsRepository,
        )
    }

    @Test
    fun deletePhoto_removesFilesAndRecord() = runTest {
        coEvery { photoRepository.getPhoto("photo-1") } returns samplePhoto
        service.deletePhoto("photo-1")
        verify { mediaStore.delete(Uri.parse(samplePhoto.originalContentUri)) }
        verify { mediaStore.delete(Uri.parse(samplePhoto.stampedContentUri)) }
        coVerify { photoRepository.delete("photo-1") }
    }

    @Test
    fun deletePhoto_missingId_isNoOp() = runTest {
        coEvery { photoRepository.getPhoto("missing") } returns null
        service.deletePhoto("missing")
        coVerify(exactly = 0) { photoRepository.delete(any()) }
    }

    @Test
    fun restamp_notFound_returnsFailure() = runTest {
        coEvery { photoRepository.getPhoto("missing") } returns null
        val outcome = service.restamp("missing", LocalDateTime.now())
        assertTrue(outcome.isFailure)
        assertEquals(ProcessingError.NotFound, outcome.exceptionOrNull()?.unwrapProcessingError())
    }

    @Test
    fun processBatch_empty_aborts() = runTest {
        val result = service.processBatch(
            uris = emptyList(),
            baseDateTime = LocalDateTime.now(),
            source = PhotoSource.IMPORT,
        )
        assertTrue(result.aborted)
        assertEquals("Нет файлов для обработки", result.abortReason)
    }

    @Test
    fun processBatch_oneFailure_continuesQueue() = runTest {
        val uri1 = Uri.parse("content://one")
        val uri2 = Uri.parse("content://two")
        coEvery { mediaStore.openInputStream(uri1) } throws RuntimeException("read failed")
        coEvery { mediaStore.openInputStream(uri2) } throws RuntimeException("read failed")

        val result = service.processBatch(
            uris = listOf(uri1, uri2),
            baseDateTime = LocalDateTime.of(2026, 7, 3, 10, 0, 0),
            source = PhotoSource.IMPORT,
        )

        assertFalse(result.aborted)
        assertEquals(2, result.items.size)
        assertEquals(0, result.successCount)
        assertEquals(2, result.failureCount)
    }

    @Test
    fun restamp_readsFromOriginalUri_notStamped() = runTest {
        val newDateTime = LocalDateTime.of(2026, 12, 31, 23, 59, 58)
        coEvery { photoRepository.getPhoto("photo-1") } returns samplePhoto
        coEvery { mediaStore.openInputStream(Uri.parse(samplePhoto.originalContentUri)) } throws
            IllegalStateException("must use original")

        service.restamp("photo-1", newDateTime)

        coVerify { mediaStore.openInputStream(Uri.parse(samplePhoto.originalContentUri)) }
        coVerify(exactly = 0) { mediaStore.openInputStream(Uri.parse(samplePhoto.stampedContentUri)) }
    }

    @Test
    fun processSingle_noSource_returnsError() = runTest {
        val outcome = service.processSingle(
            StampRequest(
                dateTime = LocalDateTime.now(),
                source = PhotoSource.CAMERA,
            ),
        )
        assertTrue(outcome.isFailure)
        assertEquals(ProcessingError.NoSource, outcome.exceptionOrNull()?.unwrapProcessingError())
        coVerify(exactly = 0) { photoRepository.save(any()) }
    }

    @Test
    fun processSingle_savesOriginalStampedAndRecord() = runTest {
        val dateTime = LocalDateTime.of(2026, 3, 15, 12, 0, 0)
        val originalSaved = SavedImage(
            uri = Uri.parse("content://orig"),
            relativePath = "DCIM/Timeshtamp/originals/orig_cam.jpg",
            displayName = "orig_cam.jpg",
        )
        val stampedSaved = SavedImage(
            uri = Uri.parse("content://stamp"),
            relativePath = "DCIM/Timeshtamp/stamped/cam.jpg",
            displayName = "cam.jpg",
        )
        coEvery {
            mediaStore.saveBytes(jpegBytes, StoragePaths.ORIGINALS, "orig_cam.jpg", any(), any())
        } returns originalSaved
        coEvery {
            mediaStore.saveBytes(any(), StoragePaths.STAMPED, "cam.jpg", any(), any())
        } returns stampedSaved

        val outcome = service.processSingle(
            StampRequest(
                sourceBytes = jpegBytes,
                dateTime = dateTime,
                source = PhotoSource.CAMERA,
                displayName = "cam.jpg",
            ),
        )

        assertTrue(outcome.isSuccess)
        val record = outcome.getOrThrow()
        assertEquals(originalSaved.uri.toString(), record.originalContentUri)
        assertEquals(stampedSaved.uri.toString(), record.stampedContentUri)
        assertEquals(TimeAdvance.toEpochMillis(dateTime), record.appliedTimestampMs)
        coVerify { visibilityManager.ensureOriginalsHidden() }
        coVerify { photoRepository.save(match { it.id.isNotEmpty() }) }
    }

    @Test
    fun processSingle_decodeFailure_deletesOriginal() = runTest {
        mockkObject(BitmapUtils)
        try {
            every { BitmapUtils.decodeWithExifRotation(any<ByteArray>()) } throws
                IllegalArgumentException("Unable to decode image")
            val originalSaved = SavedImage(
                uri = Uri.parse("content://orig-orphan"),
                relativePath = "DCIM/Timeshtamp/originals/orig_bad.jpg",
                displayName = "orig_bad.jpg",
            )
            coEvery {
                mediaStore.saveBytes(any(), StoragePaths.ORIGINALS, "orig_bad.jpg", any(), any())
            } returns originalSaved

            val outcome = service.processSingle(
                StampRequest(
                    sourceBytes = jpegBytes,
                    dateTime = LocalDateTime.now(),
                    source = PhotoSource.CAMERA,
                    displayName = "bad.jpg",
                ),
            )

            assertTrue(outcome.isFailure)
            assertEquals(ProcessingError.DecodeFailed, outcome.exceptionOrNull()?.unwrapProcessingError())
            verify { mediaStore.delete(originalSaved.uri) }
            coVerify(exactly = 0) { photoRepository.save(any()) }
        } finally {
            unmockkObject(BitmapUtils)
        }
    }

    @Test
    fun processSingle_roomSaveFailure_deletesSavedFiles() = runTest {
        val originalSaved = SavedImage(
            uri = Uri.parse("content://orig"),
            relativePath = "DCIM/Timeshtamp/originals/orig_cam.jpg",
            displayName = "orig_cam.jpg",
        )
        val stampedSaved = SavedImage(
            uri = Uri.parse("content://stamp"),
            relativePath = "DCIM/Timeshtamp/stamped/cam.jpg",
            displayName = "cam.jpg",
        )
        coEvery {
            mediaStore.saveBytes(jpegBytes, StoragePaths.ORIGINALS, "orig_cam.jpg", any(), any())
        } returns originalSaved
        coEvery {
            mediaStore.saveBytes(any(), StoragePaths.STAMPED, "cam.jpg", any(), any())
        } returns stampedSaved
        coEvery { photoRepository.save(any()) } throws RuntimeException("room failed")

        val outcome = service.processSingle(
            StampRequest(
                sourceBytes = jpegBytes,
                dateTime = LocalDateTime.now(),
                source = PhotoSource.CAMERA,
                displayName = "cam.jpg",
            ),
        )

        assertTrue(outcome.isFailure)
        verify { mediaStore.delete(stampedSaved.uri) }
        verify { mediaStore.delete(originalSaved.uri) }
    }

    @Test
    fun restamp_savesBeforeDeleteOldStamped() = runTest {
        val newDateTime = LocalDateTime.of(2026, 6, 1, 10, 0, 0)
        val newStamped = SavedImage(
            uri = Uri.parse("content://media/stamped-new"),
            relativePath = "DCIM/Timeshtamp/stamped/x.jpg",
            displayName = "x.jpg",
        )
        coEvery { photoRepository.getPhoto("photo-1") } returns samplePhoto
        coEvery { mediaStore.openInputStream(Uri.parse(samplePhoto.originalContentUri)) } returns
            ByteArrayInputStream(jpegBytes)
        coEvery {
            mediaStore.saveBytes(any(), "DCIM/Timeshtamp/stamped", "x.jpg", any(), any())
        } returns newStamped

        val outcome = service.restamp("photo-1", newDateTime)
        assertTrue(outcome.isSuccess)

        coVerifyOrder {
            mediaStore.saveBytes(any(), "DCIM/Timeshtamp/stamped", "x.jpg", any(), any())
            photoRepository.save(match { it.stampedContentUri == newStamped.uri.toString() })
        }
        verify { mediaStore.delete(Uri.parse(samplePhoto.stampedContentUri)) }
    }

    @Test
    fun restamp_saveFailure_keepsOldStamped() = runTest {
        coEvery { photoRepository.getPhoto("photo-1") } returns samplePhoto
        coEvery { mediaStore.openInputStream(Uri.parse(samplePhoto.originalContentUri)) } returns
            ByteArrayInputStream(jpegBytes)
        coEvery {
            mediaStore.saveBytes(any(), "DCIM/Timeshtamp/stamped", any(), any(), any())
        } throws RuntimeException("save failed")

        val outcome = service.restamp("photo-1", LocalDateTime.now())
        assertTrue(outcome.isFailure)

        verify(exactly = 0) { mediaStore.delete(Uri.parse(samplePhoto.stampedContentUri)) }
        coVerify(exactly = 0) { photoRepository.save(any()) }
    }

    @Test
    fun processBatch_tooManyFiles_aborts() = runTest {
        val uris = List(1000) { Uri.parse("content://file/$it") }
        val result = service.processBatch(
            uris = uris,
            baseDateTime = LocalDateTime.now(),
            source = PhotoSource.IMPORT,
        )
        assertTrue(result.aborted)
        assertTrue(result.abortReason?.contains("999") == true)
        coVerify(exactly = 0) { mediaStore.saveBytes(any(), any(), any(), any(), any()) }
    }

    @Test
    fun compressStampedPhoto_readsOriginalAndSetsFlag() = runTest {
        val compression = StampCompressionSettings(targetMegapixels = 3f, targetSizeKb = 300)
        every { settingsRepository.settings } returns flowOf(StampSettings(compression = compression))
        val originalUriSlot = slot<Uri>()
        val newStamped = SavedImage(
            uri = Uri.parse("content://media/stamped-new"),
            relativePath = "DCIM/Timeshtamp/stamped/x.jpg",
            displayName = "x.jpg",
        )
        coEvery { photoRepository.getPhoto("photo-1") } returns samplePhoto
        coEvery { mediaStore.openInputStream(capture(originalUriSlot)) } returns
            ByteArrayInputStream(largeJpegBytes)
        coEvery {
            mediaStore.saveBytes(any(), "DCIM/Timeshtamp/stamped", "x.jpg", any(), any())
        } returns newStamped

        val outcome = service.compressStampedPhoto("photo-1")

        assertTrue(outcome.isSuccess)
        assertEquals(Uri.parse(samplePhoto.originalContentUri), originalUriSlot.captured)
        coVerify {
            photoRepository.save(match { it.stampCompressed && it.id == "photo-1" })
        }
        verify { mediaStore.delete(Uri.parse(samplePhoto.stampedContentUri)) }
    }

    @Test
    fun restamp_whenStampCompressed_recompressesStampedCopy() = runTest {
        val compression = StampCompressionSettings(targetMegapixels = 2f, targetSizeKb = 300)
        every { settingsRepository.settings } returns flowOf(StampSettings(compression = compression))
        val compressedPhoto = samplePhoto.copy(stampCompressed = true)
        val bytesSlot = slot<ByteArray>()
        val newStamped = SavedImage(
            uri = Uri.parse("content://media/stamped-new"),
            relativePath = "DCIM/Timeshtamp/stamped/x.jpg",
            displayName = "x.jpg",
        )
        coEvery { photoRepository.getPhoto("photo-1") } returns compressedPhoto
        coEvery { mediaStore.openInputStream(Uri.parse(compressedPhoto.originalContentUri)) } returns
            ByteArrayInputStream(largeJpegBytes)
        coEvery {
            mediaStore.saveBytes(capture(bytesSlot), "DCIM/Timeshtamp/stamped", "x.jpg", any(), any())
        } returns newStamped

        val outcome = service.restamp("photo-1", LocalDateTime.of(2026, 6, 1, 10, 0, 0))

        assertTrue(outcome.isSuccess)
        assertTrue(bytesSlot.captured.size <= compression.targetSizeBytes)
        coVerify { photoRepository.save(match { it.stampCompressed }) }
    }

    @Test
    fun regenerateAllStamps_countsSuccessAndFailure() = runTest {
        val photoA = samplePhoto.copy(id = "a")
        val photoB = samplePhoto.copy(id = "b")
        coEvery { photoRepository.getAllPhotos() } returns listOf(photoA, photoB)
        coEvery { photoRepository.getPhoto("a") } returns photoA
        coEvery { photoRepository.getPhoto("b") } returns photoB
        coEvery { mediaStore.openInputStream(Uri.parse(samplePhoto.originalContentUri)) } returns
            ByteArrayInputStream(jpegBytes)
        var saveCall = 0
        coEvery {
            mediaStore.saveBytes(any(), "DCIM/Timeshtamp/stamped", any(), any(), any())
        } answers {
            saveCall++
            if (saveCall == 1) {
                SavedImage(
                    uri = Uri.parse("content://new"),
                    relativePath = "DCIM/Timeshtamp/stamped/x.jpg",
                    displayName = "x.jpg",
                )
            } else {
                throw RuntimeException("fail")
            }
        }

        val result = service.regenerateAllStamps()
        assertEquals(2, result.total)
        assertEquals(1, result.successCount)
        assertEquals(1, result.failureCount)
    }

    private fun Throwable.unwrapProcessingError(): ProcessingError = when (this) {
        is ProcessingException -> error
        else -> toProcessingError()
    }
}
