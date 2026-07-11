package com.timeshtamp.feature.settings

import com.timeshtamp.core.domain.AppThemeMode
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.storage.PhotoCatalogSyncService
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.StorageVisibilityManager
import com.timeshtamp.core.storage.TimeshtampFolderAccess
import com.timeshtamp.core.storage.prefs.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val settingsFlow = MutableStateFlow(StampSettings())
    private val settingsRepository = mockk<SettingsRepository>()
    private val visibilityManager = mockk<StorageVisibilityManager>(relaxed = true)
    private val photoProcessingService = mockk<PhotoProcessingService>(relaxed = true)
    private val photoCatalogSyncService = mockk<PhotoCatalogSyncService>(relaxed = true)
    private val folderAccess = mockk<TimeshtampFolderAccess>(relaxed = true)
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { settingsRepository.settings } returns settingsFlow
        every { settingsRepository.themeMode } returns kotlinx.coroutines.flow.flowOf(AppThemeMode.SYSTEM)
        every { settingsRepository.folderTreeUri } returns kotlinx.coroutines.flow.flowOf(null)
        coEvery { settingsRepository.updateSettings(any()) } answers {
            val transform = arg<(StampSettings) -> StampSettings>(0)
            settingsFlow.value = transform(settingsFlow.value)
        }
        viewModel = SettingsViewModel(
            settingsRepository,
            visibilityManager,
            photoProcessingService,
            photoCatalogSyncService,
            folderAccess,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun update_appliesVisibilityAfterPersist() = runTest {
        viewModel.update { it.copy(hideAllFromGallery = true) }
        advanceUntilIdle()

        coVerify { settingsRepository.updateSettings(any()) }
        coVerify { visibilityManager.ensureOriginalsHidden() }
        coVerify { visibilityManager.applyRootVisibility(match { it.hideAllFromGallery }) }
        assertTrue(settingsFlow.value.hideAllFromGallery)
    }
}
