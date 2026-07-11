package com.timeshtamp.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timeshtamp.core.domain.AppThemeMode
import com.timeshtamp.core.domain.RegenerateResult
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.storage.PhotoCatalogSyncService
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.StorageVisibilityManager
import com.timeshtamp.core.storage.SyncResult
import com.timeshtamp.core.storage.TimeshtampFolderAccess
import com.timeshtamp.core.storage.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class RegenerateUiState(
    val running: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val finished: Boolean = false,
    val cancelled: Boolean = false,
    val message: String? = null,
) {
    val progress: Float
        get() = if (total == 0) 0f else current.toFloat() / total.toFloat()
}

data class SyncUiState(
    val running: Boolean = false,
    val result: SyncResult? = null,
    val message: String? = null,
    val folderAccessGranted: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val visibilityManager: StorageVisibilityManager,
    private val photoProcessingService: PhotoProcessingService,
    private val photoCatalogSyncService: PhotoCatalogSyncService,
    private val folderAccess: TimeshtampFolderAccess,
) : ViewModel() {
    val settings: StateFlow<StampSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StampSettings(),
    )

    val themeMode: StateFlow<AppThemeMode> = settingsRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppThemeMode.SYSTEM,
    )

    val folderTreeGranted: StateFlow<Boolean> = settingsRepository.folderTreeUri
        .map { it != null }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    private val _syncState = MutableStateFlow(SyncUiState())
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun update(transform: (StampSettings) -> StampSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
            val current = settingsRepository.settings.first()
            visibilityManager.ensureOriginalsHidden()
            visibilityManager.applyRootVisibility(current)
        }
    }

    private val _regenerateState = MutableStateFlow(RegenerateUiState())
    val regenerateState: StateFlow<RegenerateUiState> = _regenerateState.asStateFlow()

    private var regenerateJob: Job? = null

    fun startRegenerateAll() {
        if (_regenerateState.value.running) return
        regenerateJob = viewModelScope.launch {
            _regenerateState.value = RegenerateUiState(running = true)
            val result = photoProcessingService.regenerateAllStamps(
                shouldContinue = { isActive },
                onProgress = { progress ->
                    _regenerateState.update {
                        it.copy(
                            running = true,
                            current = progress.current,
                            total = progress.total,
                        )
                    }
                },
            )
            _regenerateState.value = RegenerateUiState(
                running = false,
                current = result.total,
                total = result.total,
                successCount = result.successCount,
                failureCount = result.failureCount,
                finished = true,
                cancelled = result.cancelled,
                message = buildRegenerateMessage(result),
            )
        }
    }

    fun cancelRegenerate() {
        regenerateJob?.cancel()
        regenerateJob = null
        _regenerateState.update {
            it.copy(running = false, cancelled = true, message = "Перегенерация отменена")
        }
    }

    fun dismissRegenerateResult() {
        _regenerateState.value = RegenerateUiState()
    }

    fun syncGallery() {
        if (_syncState.value.running) return
        viewModelScope.launch {
            _syncState.value = SyncUiState(running = true)
            val result = runCatching { photoCatalogSyncService.sync() }
            _syncState.value = if (result.isSuccess) {
                SyncUiState(
                    running = false,
                    result = result.getOrThrow(),
                    message = buildSyncMessage(result.getOrThrow()),
                )
            } else {
                SyncUiState(
                    running = false,
                    message = "Ошибка синхронизации: ${result.exceptionOrNull()?.message ?: "неизвестно"}",
                )
            }
        }
    }

    fun onFolderAccessGranted(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            runCatching { folderAccess.saveTreeAccess(uri) }
            _syncState.update {
                it.copy(
                    folderAccessGranted = true,
                    message = "Доступ к папке Timeshtamp сохранён",
                )
            }
            syncGallery()
        }
    }

    fun dismissSyncResult() {
        _syncState.value = SyncUiState(folderAccessGranted = _syncState.value.folderAccessGranted)
    }

    private fun buildSyncMessage(result: SyncResult): String {
        return when {
            result.imported == 0 && result.updated == 0 && result.errors == 0 ->
                "Синхронизация: новых записей нет"
            else -> buildString {
                append("Добавлено: ${result.imported}")
                if (result.updated > 0) append(", обновлено URI: ${result.updated}")
                if (result.skipped > 0) append(", без изменений: ${result.skipped}")
                if (result.errors > 0) append(", без пары original: ${result.errors}")
            }
        }
    }

    private fun buildRegenerateMessage(result: RegenerateResult): String {
        if (result.total == 0) return "В галерее нет фото для обработки"
        return when {
            result.cancelled -> "Отменено: обработано ${result.successCount} из ${result.total}"
            result.failureCount == 0 -> "Готово: обновлено ${result.successCount} фото"
            else -> "Готово: ${result.successCount} успешно, ${result.failureCount} с ошибкой"
        }
    }
}
