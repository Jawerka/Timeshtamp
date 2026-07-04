package com.timeshtamp.feature.camera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.toProcessingError
import com.timeshtamp.core.domain.userMessage
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.StampRequest
import com.timeshtamp.core.storage.prefs.LastStampDateTimeStore
import com.timeshtamp.core.storage.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class CaptureFeedback {
    Ready,
    Saving,
    Saved,
}

enum class CaptureFlashMode {
    OFF,
    AUTO,
    ON,
}

data class FlashUiState(
    val captureMode: CaptureFlashMode = CaptureFlashMode.OFF,
    val torchOn: Boolean = false,
)

data class CameraUiState(
    val dateTime: LocalDateTime = LocalDateTime.now(),
    val stampText: String = StampFormat.format(LocalDateTime.now()),
    val captureFeedback: CaptureFeedback = CaptureFeedback.Ready,
    val isCameraReady: Boolean = false,
    val flashState: FlashUiState = FlashUiState(),
    val focusPoint: Pair<Float, Float>? = null,
    val focusVisible: Boolean = false,
    val message: String? = null,
    val showTimeSheet: Boolean = false,
    val showDateSheet: Boolean = false,
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val photoProcessingService: PhotoProcessingService,
    private val settingsRepository: SettingsRepository,
    private val lastStampDateTimeStore: LastStampDateTimeStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    val settings: StateFlow<StampSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StampSettings(),
    )

    init {
        viewModelScope.launch {
            lastStampDateTimeStore.awaitLoaded()?.let { saved ->
                applyDateTime(saved, persist = false)
            }
        }
    }

    fun setCameraReady(ready: Boolean) = _uiState.update { it.copy(isCameraReady = ready) }

    fun cycleFlashMode() {
        _uiState.update { state ->
            val next = when (state.flashState.captureMode) {
                CaptureFlashMode.OFF -> CaptureFlashMode.AUTO
                CaptureFlashMode.AUTO -> CaptureFlashMode.ON
                CaptureFlashMode.ON -> CaptureFlashMode.OFF
            }
            state.copy(flashState = FlashUiState(captureMode = next, torchOn = false))
        }
    }

    fun toggleTorch() {
        _uiState.update { state ->
            val torchOn = !state.flashState.torchOn
            state.copy(
                flashState = FlashUiState(
                    captureMode = if (torchOn) CaptureFlashMode.OFF else state.flashState.captureMode,
                    torchOn = torchOn,
                ),
            )
        }
    }

    fun showFocusAt(x: Float, y: Float) {
        _uiState.update { it.copy(focusPoint = x to y, focusVisible = true) }
    }

    fun hideFocusIndicator() {
        _uiState.update { it.copy(focusVisible = false) }
    }

    fun openTimeSheet() = _uiState.update { it.copy(showTimeSheet = true) }
    fun openDateSheet() = _uiState.update { it.copy(showDateSheet = true) }
    fun closeSheets() = _uiState.update { it.copy(showTimeSheet = false, showDateSheet = false) }

    fun updateTime(hour: Int, minute: Int, second: Int) {
        viewModelScope.launch {
            val updated = _uiState.value.dateTime.withHour(hour).withMinute(minute).withSecond(second)
            applyDateTime(updated, persist = true, closeTimeSheet = true)
        }
    }

    fun updateDate(day: Int, month: Int, year: Int) {
        val safeDay = day.coerceIn(1, LocalDate.of(year, month, 1).lengthOfMonth())
        viewModelScope.launch {
            runCatching {
                val updated = _uiState.value.dateTime.withYear(year).withMonth(month).withDayOfMonth(safeDay)
                applyDateTime(updated, persist = true, closeDateSheet = true)
            }.getOrElse {
                _uiState.update { it.copy(message = "Некорректная дата", showDateSheet = false) }
            }
        }
    }

    fun capture(jpegBytes: ByteArray) {
        viewModelScope.launch {
            var started = false
            _uiState.update { state ->
                if (state.captureFeedback != CaptureFeedback.Ready) {
                    state
                } else {
                    started = true
                    state.copy(captureFeedback = CaptureFeedback.Saving, message = null)
                }
            }
            if (!started) return@launch
            try {
                if (jpegBytes.isEmpty()) throw IllegalArgumentException("Пустой снимок")
                val current = _uiState.value.dateTime
                val outcome = photoProcessingService.processSingle(
                    StampRequest(
                        sourceBytes = jpegBytes,
                        dateTime = current,
                        source = PhotoSource.CAMERA,
                        displayName = "cam_${System.currentTimeMillis()}.jpg",
                    ),
                )
                outcome.fold(
                    onSuccess = {
                        val prefs = settingsRepository.settings.first()
                        val next = TimeAdvance.advance(
                            current = current,
                            minSeconds = prefs.offsetMinSeconds,
                            maxSeconds = prefs.offsetMaxSeconds,
                            randomizeSeconds = prefs.randomizeSeconds,
                        )
                        applyDateTime(next, persist = true)
                        _uiState.update { it.copy(captureFeedback = CaptureFeedback.Saved) }
                        delay(1_400)
                        _uiState.update {
                            if (it.captureFeedback == CaptureFeedback.Saved) {
                                it.copy(captureFeedback = CaptureFeedback.Ready)
                            } else {
                                it
                            }
                        }
                    },
                    onFailure = { ex ->
                        _uiState.update {
                            it.copy(
                                captureFeedback = CaptureFeedback.Ready,
                                message = ex.toProcessingError().userMessage(),
                            )
                        }
                    },
                )
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        captureFeedback = CaptureFeedback.Ready,
                        message = ex.message ?: "Ошибка сохранения",
                    )
                }
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private suspend fun applyDateTime(
        dateTime: LocalDateTime,
        persist: Boolean,
        closeTimeSheet: Boolean = false,
        closeDateSheet: Boolean = false,
    ) {
        _uiState.update { state ->
            state.copy(
                dateTime = dateTime,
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
