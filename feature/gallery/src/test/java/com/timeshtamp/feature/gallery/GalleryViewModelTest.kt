package com.timeshtamp.feature.gallery

import android.content.Intent
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.PhotoRepository
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    private val photosFlow = MutableStateFlow<List<PhotoRecord>>(emptyList())
    private val photoRepository = mockk<PhotoRepository>()
    private val photoProcessingService = mockk<PhotoProcessingService>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private lateinit var viewModel: GalleryViewModel

    private val photoA = samplePhoto("a")
    private val photoB = samplePhoto("b")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { photoRepository.observePhotos() } returns photosFlow
        every { settingsRepository.settings } returns kotlinx.coroutines.flow.flowOf(
            com.timeshtamp.core.domain.StampSettings(),
        )
        photosFlow.value = listOf(photoA, photoB)
        viewModel = GalleryViewModel(photoRepository, photoProcessingService, settingsRepository)
        dispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun enterSelectionMode_selectsPhotoAndClosesViewer() = runTest {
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
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoA.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.selectionMode)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun openViewer_blockedDuringSelection() = runTest {
        viewModel.enterSelectionMode(photoA.id)
        viewModel.openViewer(photoB)
        assertFalse(viewModel.uiState.value.viewerOpen)
    }

    @Test
    fun openDateTimeSheet_setsSheetFlag() = runTest {
        viewModel.openViewer(photoA)
        viewModel.openDateTimeSheet()
        assertTrue(viewModel.uiState.value.showDateTimeSheet)
    }

    @Test
    fun openStampStyleSheet_setsSheetFlag() = runTest {
        coEvery { settingsRepository.settings } returns kotlinx.coroutines.flow.flowOf(
            com.timeshtamp.core.domain.StampSettings(),
        )
        viewModel.openViewer(photoA)
        viewModel.openStampStyleSheet()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showStampStyleSheet)
        assertNotNull(state.stampStyleDraft)
    }

    @Test
    fun shareSelectedIntent_singleUsesSendAction() = runTest {
        viewModel.enterSelectionMode(photoA.id)
        val intent = viewModel.shareSelectedIntent()
        assertNotNull(intent)
        assertEquals(Intent.ACTION_SEND, intent!!.action)
    }

    @Test
    fun shareSelectedIntent_multipleUsesSendMultiple() = runTest {
        viewModel.enterSelectionMode(photoA.id)
        viewModel.toggleSelection(photoB.id)
        val intent = viewModel.shareSelectedIntent()
        assertNotNull(intent)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, intent!!.action)
    }

    @Test
    fun confirmBatchDelete_clearsSelection() = runTest {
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
    fun restamp_invalidDate_showsMessage() = runTest {
        viewModel.openViewer(photoA)
        viewModel.restamp(10, 0, 0, 31, 2, 2025)
        advanceUntilIdle()
        assertEquals("Некорректная дата", viewModel.uiState.value.message)
        coVerify(exactly = 0) { photoProcessingService.restamp(any(), any(), any()) }
    }

    @Test
    fun restamp_closesSheetOnSuccess() = runTest {
        viewModel.openViewer(photoA)
        viewModel.openDateTimeSheet()
        coEvery { photoProcessingService.restamp(photoA.id, any(), any()) } returns Result.success(photoA)

        viewModel.restamp(1, 2, 3, 4, 5, 2026)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.showDateTimeSheet)
        assertNotNull(state.message)
    }

    @Test
    fun photosListShrinks_clampsViewerIndex() = runTest {
        viewModel.openViewer(photoB)
        photosFlow.value = listOf(photoA)
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.viewerIndex)
        assertTrue(viewModel.uiState.value.viewerOpen)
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
    )
}
