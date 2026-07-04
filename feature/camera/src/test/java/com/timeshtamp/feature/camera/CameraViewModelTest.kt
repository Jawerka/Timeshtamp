package com.timeshtamp.feature.camera

import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.prefs.LastStampDateTimeStore
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDateTime
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CameraViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val photoProcessingService = mockk<PhotoProcessingService>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private val lastStampDateTimeStore = mockk<LastStampDateTimeStore>()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { settingsRepository.settings } returns flowOf(
            StampSettings(offsetMinSeconds = 120, offsetMaxSeconds = 120, randomizeSeconds = false),
        )
        every { settingsRepository.lastStampDateTime } returns flowOf(null)
        coEvery { settingsRepository.setLastStampDateTime(any()) } returns Unit
        coEvery { lastStampDateTimeStore.awaitLoaded() } returns null
        coEvery { lastStampDateTimeStore.save(any()) } returns Unit
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): CameraViewModel =
        CameraViewModel(photoProcessingService, settingsRepository, lastStampDateTimeStore)

    @Test
    fun capture_success_noSnackbarMessage_usesSavedFeedback() = runTest {
        val viewModel = createViewModel()
        viewModel.updateTime(10, 0, 0)
        advanceUntilIdle()
        val before = viewModel.uiState.value.dateTime
        coEvery { photoProcessingService.processSingle(any()) } returns Result.success(mockk(relaxed = true))

        viewModel.capture(ByteArray(10) { it.toByte() })
        runCurrent()

        val state = viewModel.uiState.value
        assertNull("Success must not set snackbar message", state.message)
        assertEquals(CaptureFeedback.Saved, state.captureFeedback)
        assertEquals(StampFormat.format(before.plusSeconds(120)), state.stampText)
    }

    @Test
    fun capture_emptyBytes_setsErrorMessage() = runTest {
        val viewModel = createViewModel()
        viewModel.capture(ByteArray(0))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CaptureFeedback.Ready, state.captureFeedback)
        assertEquals("Пустой снимок", state.message)
    }

    @Test
    fun capture_feedbackReturnsToReadyAfterDelay() = runTest {
        val viewModel = createViewModel()
        coEvery { photoProcessingService.processSingle(any()) } returns Result.success(mockk(relaxed = true))
        viewModel.capture(byteArrayOf(1, 2, 3))
        runCurrent()
        assertEquals(CaptureFeedback.Saved, viewModel.uiState.value.captureFeedback)

        advanceTimeBy(1_500)
        assertEquals(CaptureFeedback.Ready, viewModel.uiState.value.captureFeedback)
    }

    @Test
    fun updateDate_coercesInvalidDayForMonth() = runTest {
        val viewModel = createViewModel()
        viewModel.updateDate(day = 31, month = 2, year = 2025)
        advanceUntilIdle()
        assertEquals(28, viewModel.uiState.value.dateTime.dayOfMonth)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun cycleFlashMode_offAutoOnOff() = runTest {
        val viewModel = createViewModel()
        assertEquals(CaptureFlashMode.OFF, viewModel.uiState.value.flashState.captureMode)
        viewModel.cycleFlashMode()
        assertEquals(CaptureFlashMode.AUTO, viewModel.uiState.value.flashState.captureMode)
        viewModel.cycleFlashMode()
        assertEquals(CaptureFlashMode.ON, viewModel.uiState.value.flashState.captureMode)
        viewModel.cycleFlashMode()
        assertEquals(CaptureFlashMode.OFF, viewModel.uiState.value.flashState.captureMode)
    }

    @Test
    fun toggleTorch_turnsOffCaptureFlashModes() = runTest {
        val viewModel = createViewModel()
        viewModel.cycleFlashMode()
        viewModel.cycleFlashMode()
        assertEquals(CaptureFlashMode.ON, viewModel.uiState.value.flashState.captureMode)
        viewModel.toggleTorch()
        assertTrue(viewModel.uiState.value.flashState.torchOn)
        assertEquals(CaptureFlashMode.OFF, viewModel.uiState.value.flashState.captureMode)
    }

    @Test
    fun capture_callsProcessSingleWithCameraSource() = runTest {
        val viewModel = createViewModel()
        coEvery { photoProcessingService.processSingle(any()) } returns Result.success(mockk(relaxed = true))
        viewModel.capture(byteArrayOf(1))
        advanceUntilIdle()

        coVerify {
            photoProcessingService.processSingle(
                match { it.source == com.timeshtamp.core.domain.PhotoSource.CAMERA && it.sourceBytes != null },
            )
        }
    }

    @Test
    fun capture_ignoresConcurrentCallsWhileSaving() = runTest {
        val viewModel = createViewModel()
        coEvery { photoProcessingService.processSingle(any()) } coAnswers {
            kotlinx.coroutines.delay(1_000)
            Result.success(mockk(relaxed = true))
        }
        viewModel.capture(byteArrayOf(1, 2, 3))
        viewModel.capture(byteArrayOf(4, 5, 6))
        runCurrent()
        coVerify(exactly = 1) { photoProcessingService.processSingle(any()) }
    }

    @Test
    fun init_restoresLastStampDateTimeFromSettings() = runTest {
        val saved = LocalDateTime.of(2025, 6, 15, 14, 30, 45)
        coEvery { lastStampDateTimeStore.awaitLoaded() } returns saved
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(saved, viewModel.uiState.value.dateTime)
        assertEquals(StampFormat.format(saved), viewModel.uiState.value.stampText)
    }

    @Test
    fun updateTime_persistsLastStampDateTime() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.updateTime(9, 8, 7)
        advanceUntilIdle()

        coVerify {
            lastStampDateTimeStore.save(
                match { it.hour == 9 && it.minute == 8 && it.second == 7 },
            )
        }
    }
}
