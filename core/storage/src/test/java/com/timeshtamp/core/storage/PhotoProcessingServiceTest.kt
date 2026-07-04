package com.timeshtamp.core.storage

import android.net.Uri
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
    private val visibilityManager = mockk<StorageVisibilityManager>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private lateinit var service: PhotoProcessingService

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
        service = PhotoProcessingService(
            mediaStoreStorage = mediaStore,
            photoRepository = photoRepository,
            visibilityManager = visibilityManager,
            settingsRepository = settingsRepository,
        )
    }

    @Test
    fun deletePhoto_removesFilesAndRecord() = runTest {
        coEvery { photoRepository.getPhoto("photo-1") } returns samplePhoto
        service.deletePhoto("photo-1")
        coVerify { mediaStore.delete(Uri.parse(samplePhoto.originalContentUri)) }
        coVerify { mediaStore.delete(Uri.parse(samplePhoto.stampedContentUri)) }
        coVerify { photoRepository.delete("photo-1") }
    }

    @Test
    fun deletePhoto_missingId_isNoOp() = runTest {
        coEvery { photoRepository.getPhoto("missing") } returns null
        service.deletePhoto("missing")
        coVerify(exactly = 0) { photoRepository.delete(any()) }
    }

    @Test
    fun restamp_notFound_throws() = runTest {
        coEvery { photoRepository.getPhoto("missing") } returns null
        try {
            service.restamp("missing", LocalDateTime.now())
            error("Expected exception")
        } catch (ex: IllegalArgumentException) {
            assertEquals("Photo not found", ex.message)
        }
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
        coEvery {
            mediaStore.openInputStream(uri1)
        } throws RuntimeException("read failed")
        coEvery {
            mediaStore.openInputStream(uri2)
        } throws RuntimeException("read failed")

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

        try {
            service.restamp("photo-1", newDateTime)
        } catch (_: IllegalStateException) {
            // expected from our stub
        }

        coVerify { mediaStore.openInputStream(Uri.parse(samplePhoto.originalContentUri)) }
        coVerify(exactly = 0) { mediaStore.openInputStream(Uri.parse(samplePhoto.stampedContentUri)) }
    }
}
