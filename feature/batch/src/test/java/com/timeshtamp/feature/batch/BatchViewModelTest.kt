package com.timeshtamp.feature.batch

import android.net.Uri
import com.timeshtamp.core.domain.BatchResult
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.prefs.LastStampDateTimeStore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class BatchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val photoProcessingService = mockk<PhotoProcessingService>()
    private val lastStampDateTimeStore = mockk<LastStampDateTimeStore>(relaxed = true)
    private lateinit var viewModel: BatchViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { lastStampDateTimeStore.awaitLoaded() } returns null
        viewModel = BatchViewModel(photoProcessingService, lastStampDateTimeStore)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun process_emptyUris_isNoOp() = runTest {
        viewModel.process(emptyList())
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.processing)
        assertNull(viewModel.uiState.value.result)
    }

    @Test
    fun process_updatesProgressAndResult() = runTest {
        val uris = listOf(Uri.parse("content://one"), Uri.parse("content://two"))
        val expected = BatchResult(items = emptyList())
        coEvery {
            photoProcessingService.processBatch(
                uris = uris,
                baseDateTime = any(),
                source = any(),
                onProgress = any(),
            )
        } answers {
            val callback = arg<(Int, Int, com.timeshtamp.core.domain.BatchItemResult) -> Unit>(3)
            callback(1, 2, com.timeshtamp.core.domain.BatchItemResult("a"))
            callback(2, 2, com.timeshtamp.core.domain.BatchItemResult("b"))
            expected
        }

        viewModel.process(uris)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.processing)
        assertEquals(1f, state.progress)
        assertEquals(expected, state.result)
    }

    @Test
    fun setBaseDateTime_updatesStampText() = runTest {
        val dt = LocalDateTime.of(2026, 1, 2, 3, 4, 5)
        viewModel.setBaseDateTime(dt)
        advanceUntilIdle()
        assertEquals("02.01.2026 03:04:05", viewModel.uiState.value.stampText)
    }
}
