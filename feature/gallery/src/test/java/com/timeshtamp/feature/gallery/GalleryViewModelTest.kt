package com.timeshtamp.feature.gallery

import android.content.Intent
import android.net.Uri
import com.timeshtamp.core.storage.BatchCompressResult
import com.timeshtamp.core.storage.CompressProgress
import com.timeshtamp.core.storage.CompressStampResult
import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.storage.AlbumRepository
import com.timeshtamp.core.storage.PhotoPdfExporter
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.PhotoRenameService
import com.timeshtamp.core.storage.PhotoRepository
import com.timeshtamp.core.storage.SavedPdf
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class GalleryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val albumPhotosFlow = MutableStateFlow<List<PhotoRecord>>(emptyList())
    private val allPhotosFlow = MutableStateFlow<List<PhotoRecord>>(emptyList())
    private val photoRepository = mockk<PhotoRepository>()
    private val photoProcessingService = mockk<PhotoProcessingService>(relaxed = true)
    private val photoRenameService = mockk<PhotoRenameService>(relaxed = true)
    private val photoPdfExporter = mockk<PhotoPdfExporter>()
    private val albumRepository = mockk<AlbumRepository>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private lateinit var viewModel: GalleryViewModel

    private val defaultAlbum = Album(
        id = AlbumDefaults.ID,
        name = AlbumDefaults.NAME,
        slug = AlbumDefaults.SLUG,
        createdAtMs = 1L,
    )

    private val photoA = samplePhoto("a")
    private val photoB = samplePhoto("b")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { photoRepository.observePhotos() } returns allPhotosFlow
        every { photoRepository.observePhotosInAlbum(AlbumDefaults.ID) } returns albumPhotosFlow
        every { settingsRepository.settings } returns flowOf(StampSettings())
        every { settingsRepository.gallerySortMode } returns flowOf(GallerySortMode.ASSIGNED_DESC)
        every { albumRepository.observeAlbums() } returns flowOf(listOf(defaultAlbum))
        coEvery { albumRepository.ensureDefaultAlbum() } returns defaultAlbum
        coEvery { albumRepository.getAlbum(AlbumDefaults.ID) } returns defaultAlbum
        allPhotosFlow.value = listOf(photoA, photoB)
        albumPhotosFlow.value = listOf(photoA, photoB)
        viewModel = GalleryViewModel(
            photoRepository,
            photoProcessingService,
            photoRenameService,
            photoPdfExporter,
            albumRepository,
            settingsRepository,
        )
        dispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun openAlbum_showsPhotos() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        assertEquals(AlbumDefaults.ID, viewModel.uiState.value.currentAlbumId)
        assertEquals(2, viewModel.uiState.value.photos.size)
    }

    @Test
    fun enterSelectionMode_selectsPhotoAndClosesViewer() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.openViewer(photoA)
        viewModel.enterSelectionMode(photoA.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.selectionMode)
        assertEquals(setOf(photoA.id), state.selectedIds)
        assertFalse(state.viewerOpen)
    }

    @Test
    fun toggleSelection_deselectLast_exitsSelectionMode() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoA.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.selectionMode)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun openViewer_blockedDuringSelection() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.openViewer(photoB)
        assertFalse(viewModel.uiState.value.viewerOpen)
    }

    @Test
    fun shareSelectedIntent_singleUsesSendAction() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        val intent = viewModel.shareSelectedIntent()
        assertNotNull(intent)
        assertEquals(Intent.ACTION_SEND, intent!!.action)
    }

    @Test
    fun exportSelectedToPdf_callsExporterAndReturnsShareIntent() = runTest {
        val pdfUri = Uri.parse("content://download/export.pdf")
        coEvery {
            photoPdfExporter.export(any(), any())
        } returns Result.success(
            SavedPdf(
                uri = pdfUri,
                displayName = "export.pdf",
                relativePath = "Download/Timeshtamp/export.pdf",
            ),
        )
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoB.id)

        var shareIntent: Intent? = null
        viewModel.exportSelectedToPdf { shareIntent = it }
        advanceUntilIdle()

        coVerify {
            photoPdfExporter.export(
                match { photos -> photos.map { it.id } == listOf("a", "b") },
                AlbumDefaults.NAME,
            )
        }
        assertNotNull(shareIntent)
        assertEquals(Intent.ACTION_SEND, shareIntent!!.action)
        assertEquals("application/pdf", shareIntent!!.type)
        assertEquals(pdfUri, shareIntent!!.getParcelableExtra(Intent.EXTRA_STREAM))
        assertTrue(viewModel.uiState.value.message!!.contains("PDF сохранён"))
        assertFalse(viewModel.uiState.value.isProcessing)
    }

    @Test
    fun confirmBatchCompress_callsServiceAndShowsSummary() = runTest {
        coEvery {
            photoProcessingService.compressStampedPhotos(
                photoIds = listOf("a", "b"),
                shouldContinue = any(),
                onProgress = any(),
            )
        } returns BatchCompressResult(successCount = 2, failureCount = 0)
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoB.id)

        viewModel.confirmBatchCompress()
        advanceUntilIdle()

        coVerify {
            photoProcessingService.compressStampedPhotos(
                photoIds = listOf("a", "b"),
                shouldContinue = any(),
                onProgress = any(),
            )
        }
        assertEquals("Сжато: 2", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isProcessing)
        assertFalse(viewModel.uiState.value.selectionMode)
        assertTrue(viewModel.compressState.value.finished)
    }

    @Test
    fun confirmBatchCompress_updatesProgress() = runTest {
        val progressSlot = slot<(CompressProgress) -> Unit>()
        coEvery {
            photoProcessingService.compressStampedPhotos(
                photoIds = listOf("a", "b"),
                shouldContinue = any(),
                onProgress = capture(progressSlot),
            )
        } answers {
            progressSlot.captured(CompressProgress(current = 1, total = 2))
            progressSlot.captured(CompressProgress(current = 2, total = 2))
            BatchCompressResult(successCount = 2, failureCount = 0)
        }
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoB.id)

        viewModel.confirmBatchCompress()
        advanceUntilIdle()

        assertEquals(2, viewModel.compressState.value.current)
        assertEquals(2, viewModel.compressState.value.total)
    }

    @Test
    fun confirmBatchCompress_inCustomAlbum_compressesSelectedPhotos() = runTest {
        val customAlbumId = "vacation"
        val customAlbum = Album(
            id = customAlbumId,
            name = "Отпуск",
            slug = "vacation",
            createdAtMs = 2L,
        )
        val customPhotosFlow = MutableStateFlow(listOf(photoA, photoB))
        every { photoRepository.observePhotosInAlbum(customAlbumId) } returns customPhotosFlow
        coEvery { albumRepository.getAlbum(customAlbumId) } returns customAlbum
        coEvery {
            photoProcessingService.compressStampedPhotos(
                photoIds = listOf("a", "b"),
                shouldContinue = any(),
                onProgress = any(),
            )
        } returns BatchCompressResult(successCount = 2, failureCount = 0)

        viewModel.openAlbum(customAlbumId)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoB.id)

        viewModel.confirmBatchCompress()
        advanceUntilIdle()

        assertEquals(customAlbumId, viewModel.uiState.value.currentAlbumId)
        coVerify {
            photoProcessingService.compressStampedPhotos(
                photoIds = listOf("a", "b"),
                shouldContinue = any(),
                onProgress = any(),
            )
        }
        assertEquals("Сжато: 2", viewModel.uiState.value.message)
    }

    @Test
    fun startPhotoSelection_inAlbum_entersSelectionModeWithoutPreselection() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()

        viewModel.startPhotoSelection()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.selectionMode)
        assertTrue(state.selectedIds.isEmpty())
        assertEquals(AlbumDefaults.ID, state.currentAlbumId)
    }

    @Test
    fun compressCurrentPhoto_showsSummary() = runTest {
        coEvery { photoProcessingService.compressStampedPhoto("a") } returns Result.success(
            CompressStampResult(
                photo = photoA.copy(stampCompressed = true),
                outputMegapixels = 3.5f,
                outputBytes = 380 * 1024,
                targetMet = true,
            ),
        )
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.openViewer(photoA)

        viewModel.compressCurrentPhoto()
        advanceUntilIdle()

        coVerify { photoProcessingService.compressStampedPhoto("a") }
        assertTrue(viewModel.uiState.value.message!!.contains("Сжато"))
        assertFalse(viewModel.uiState.value.isProcessing)
    }

    @Test
    fun confirmBatchDelete_clearsSelection() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoB.id)
        coEvery { photoProcessingService.deletePhoto(any()) } returns Unit

        viewModel.confirmBatchDelete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.selectionMode)
        assertTrue(state.selectedIds.isEmpty())
        assertEquals(GalleryLabels.deletedCount(2), state.message)
        coVerify { photoProcessingService.deletePhoto(photoA.id) }
        coVerify { photoProcessingService.deletePhoto(photoB.id) }
    }

    @Test
    fun confirmRenameAlbum_updatesAlbumName() = runTest {
        val customAlbumId = "vacation"
        val customAlbum = Album(
            id = customAlbumId,
            name = "Отпуск",
            slug = "vacation",
            createdAtMs = 2L,
        )
        val customPhotosFlow = MutableStateFlow(listOf(photoA, photoB))
        every { photoRepository.observePhotosInAlbum(customAlbumId) } returns customPhotosFlow
        coEvery { albumRepository.getAlbum(customAlbumId) } returns customAlbum
        coEvery { albumRepository.renameAlbum(customAlbumId, "Лето 2026") } returns Unit

        viewModel.openAlbum(customAlbumId)
        advanceUntilIdle()
        viewModel.confirmRenameAlbum("Лето 2026")
        advanceUntilIdle()

        coVerify { albumRepository.renameAlbum(customAlbumId, "Лето 2026") }
        assertEquals("Лето 2026", viewModel.uiState.value.currentAlbumName)
        assertEquals("Альбом переименован", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.showRenameAlbumDialog)
    }

    @Test
    fun confirmRenameAlbum_defaultAlbum_isNoOp() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.confirmRenameAlbum("Новое имя")
        advanceUntilIdle()

        coVerify(exactly = 0) { albumRepository.renameAlbum(any(), any()) }
        assertEquals(AlbumDefaults.NAME, viewModel.uiState.value.currentAlbumName)
    }

    @Test
    fun confirmRenameByOrder_passesAlbumContext() = runTest {
        val customAlbumId = "vacation"
        val customAlbum = Album(
            id = customAlbumId,
            name = "Отпуск",
            slug = "vacation",
            createdAtMs = 2L,
        )
        val customPhotosFlow = MutableStateFlow(listOf(photoA, photoB))
        every { photoRepository.observePhotosInAlbum(customAlbumId) } returns customPhotosFlow
        coEvery { albumRepository.getAlbum(customAlbumId) } returns customAlbum
        coEvery {
            photoRenameService.renameBySortOrder(
                photos = listOf(photoA, photoB),
                sortMode = GallerySortMode.ASSIGNED_DESC,
                albumName = "Отпуск",
                isDefaultAlbum = false,
            )
        } returns Result.success(2)

        viewModel.openAlbum(customAlbumId)
        advanceUntilIdle()
        viewModel.confirmRenameByOrder()
        advanceUntilIdle()

        coVerify {
            photoRenameService.renameBySortOrder(
                photos = listOf(photoA, photoB),
                sortMode = GallerySortMode.ASSIGNED_DESC,
                albumName = "Отпуск",
                isDefaultAlbum = false,
            )
        }
        assertEquals("Переименовано файлов: 2", viewModel.uiState.value.message)
    }

    @Test
    fun restamp_invalidDate_showsMessage() = runTest {
        viewModel.openAlbum(AlbumDefaults.ID)
        advanceUntilIdle()
        viewModel.openViewer(photoA)
        viewModel.restamp(10, 0, 0, 31, 2, 2025)
        advanceUntilIdle()
        assertEquals("Некорректная дата", viewModel.uiState.value.message)
        coVerify(exactly = 0) { photoProcessingService.restamp(any(), any(), any()) }
    }

    private fun samplePhoto(id: String) = PhotoRecord(
        id = id,
        originalRelativePath = "orig/$id.jpg",
        stampedRelativePath = "stamped/$id.jpg",
        originalContentUri = "content://orig/$id",
        stampedContentUri = "content://stamped/$id",
        appliedTimestampMs = TimeAdvance.toEpochMillis(LocalDateTime.of(2026, 7, 3, 12, 0, 0)),
        source = PhotoSource.CAMERA,
        createdAtMs = 1L,
        albumId = AlbumDefaults.ID,
    )
}
