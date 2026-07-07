package com.timeshtamp.feature.batch

import android.net.Uri
import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.BatchItemResult
import com.timeshtamp.core.domain.BatchResult
import com.timeshtamp.core.domain.LunchBreakSettings
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.storage.AlbumRepository
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.prefs.LastStampDateTimeStore
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
    private val settingsRepository = mockk<SettingsRepository>()
    private val albumRepository = mockk<AlbumRepository>(relaxed = true)
    private lateinit var viewModel: BatchViewModel

    private val defaultAlbum = Album(
        id = AlbumDefaults.ID,
        name = AlbumDefaults.NAME,
        slug = AlbumDefaults.SLUG,
        createdAtMs = 1L,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { lastStampDateTimeStore.awaitLoaded() } returns null
        every { settingsRepository.settings } returns flowOf(StampSettings(lunchBreak = LunchBreakSettings()))
        every { settingsRepository.selectedAlbumId } returns flowOf(AlbumDefaults.ID)
        every { albumRepository.observeAlbums() } returns flowOf(listOf(defaultAlbum))
        coEvery { albumRepository.ensureDefaultAlbum() } returns defaultAlbum
        viewModel = BatchViewModel(
            photoProcessingService,
            lastStampDateTimeStore,
            settingsRepository,
            albumRepository,
        )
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
                albumId = any(),
                onProgress = any(),
            )
        } answers {
            val callback = arg<(Int, Int, BatchItemResult) -> Unit>(4)
            callback(1, 2, BatchItemResult("a"))
            callback(2, 2, BatchItemResult("b"))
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
    fun process_afterSuccess_advancesBaseDateTime() = runTest {
        val uris = listOf(Uri.parse("content://one"))
        val base = LocalDateTime.of(2026, 7, 3, 10, 0, 0)
        val stampedMs = TimeAdvance.toEpochMillis(base)
        viewModel.setBaseDateTime(base)
        advanceUntilIdle()

        coEvery {
            photoProcessingService.processBatch(
                uris = uris,
                baseDateTime = base,
                source = any(),
                albumId = any(),
                onProgress = any(),
            )
        } returns BatchResult(
            items = listOf(
                BatchItemResult(sourceUri = "content://one", success = true, timestampMs = stampedMs),
            ),
        )

        viewModel.process(uris)
        advanceUntilIdle()

        coVerify { lastStampDateTimeStore.save(any()) }
    }

    @Test
    fun setBaseDateTime_updatesStampText() = runTest {
        val dt = LocalDateTime.of(2026, 1, 2, 3, 4, 5)
        viewModel.setBaseDateTime(dt)
        advanceUntilIdle()
        assertEquals("02.01.2026 03:04:05", viewModel.uiState.value.stampText)
    }
}
