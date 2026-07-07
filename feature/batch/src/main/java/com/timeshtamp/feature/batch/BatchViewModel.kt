package com.timeshtamp.feature.batch

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.BatchResult
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.TimeAdvanceContext
import com.timeshtamp.core.storage.AlbumRepository
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.prefs.LastStampDateTimeStore
import com.timeshtamp.core.storage.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BatchUiState(
    val baseDateTime: LocalDateTime = LocalDateTime.now(),
    val stampText: String = StampFormat.format(LocalDateTime.now()),
    val showDateSheet: Boolean = false,
    val showTimeSheet: Boolean = false,
    val processing: Boolean = false,
    val progress: Float = 0f,
    val result: BatchResult? = null,
    val albums: List<Album> = emptyList(),
    val selectedAlbumId: String = AlbumDefaults.ID,
)

@HiltViewModel
class BatchViewModel @Inject constructor(
    private val photoProcessingService: PhotoProcessingService,
    private val lastStampDateTimeStore: LastStampDateTimeStore,
    private val settingsRepository: SettingsRepository,
    private val albumRepository: AlbumRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BatchUiState())
    val uiState: StateFlow<BatchUiState> = _uiState.asStateFlow()

    val albums = albumRepository.observeAlbums().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            albumRepository.ensureDefaultAlbum()
            lastStampDateTimeStore.awaitLoaded()?.let { saved ->
                applyBaseDateTime(saved, persist = false)
            }
            val selected = settingsRepository.selectedAlbumId.first() ?: AlbumDefaults.ID
            _uiState.update { it.copy(selectedAlbumId = selected) }
        }
        viewModelScope.launch {
            albums.collect { list ->
                _uiState.update { it.copy(albums = list) }
            }
        }
    }

    fun selectAlbum(albumId: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedAlbumId(albumId)
            _uiState.update { it.copy(selectedAlbumId = albumId) }
        }
    }

    fun process(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.processing) return
        viewModelScope.launch {
            _uiState.update { it.copy(processing = true, progress = 0f, result = null) }
            try {
                val result = photoProcessingService.processBatch(
                    uris = uris,
                    baseDateTime = _uiState.value.baseDateTime,
                    source = PhotoSource.IMPORT,
                    albumId = _uiState.value.selectedAlbumId,
                ) { current, total, _ ->
                    _uiState.update { state -> state.copy(progress = current.toFloat() / total) }
                }
                _uiState.update { it.copy(result = result, progress = 1f) }
                if (result.successCount > 0) {
                    val lastStampedMs = result.items.lastOrNull { it.success }?.timestampMs
                    if (lastStampedMs != null) {
                        val settings = settingsRepository.settings.first()
                        val lastStamped = TimeAdvance.fromEpochMillis(lastStampedMs)
                        val next = TimeAdvance.advance(lastStamped, TimeAdvanceContext.from(settings))
                        applyBaseDateTime(next, persist = true)
                    }
                }
            } finally {
                _uiState.update { it.copy(processing = false) }
            }
        }
    }

    fun setBaseDateTime(dateTime: LocalDateTime) {
        viewModelScope.launch {
            applyBaseDateTime(dateTime, persist = true)
        }
    }

    fun openDateSheet() = _uiState.update { it.copy(showDateSheet = true, showTimeSheet = false) }
    fun openTimeSheet() = _uiState.update { it.copy(showTimeSheet = true, showDateSheet = false) }
    fun closeSheets() = _uiState.update { it.copy(showDateSheet = false, showTimeSheet = false) }

    fun updateTime(hour: Int, minute: Int, second: Int) {
        viewModelScope.launch {
            val updated = _uiState.value.baseDateTime.withHour(hour).withMinute(minute).withSecond(second)
            applyBaseDateTime(updated, persist = true, closeTimeSheet = true)
        }
    }

    fun updateDate(day: Int, month: Int, year: Int) {
        val safeDay = day.coerceIn(1, java.time.LocalDate.of(year, month, 1).lengthOfMonth())
        viewModelScope.launch {
            runCatching {
                val updated = _uiState.value.baseDateTime.withYear(year).withMonth(month).withDayOfMonth(safeDay)
                applyBaseDateTime(updated, persist = true, closeDateSheet = true)
            }.getOrElse {
                _uiState.update { it.copy(showDateSheet = false) }
            }
        }
    }

    private suspend fun applyBaseDateTime(
        dateTime: LocalDateTime,
        persist: Boolean,
        closeTimeSheet: Boolean = false,
        closeDateSheet: Boolean = false,
    ) {
        _uiState.update { state ->
            state.copy(
                baseDateTime = dateTime,
                stampText = StampFormat.format(dateTime),
                showTimeSheet = if (closeTimeSheet) false else state.showTimeSheet,
                showDateSheet = if (closeDateSheet) false else state.showDateSheet,
            )
        }
        if (persist) {
            lastStampDateTimeStore.save(dateTime)
        }
    }
}
