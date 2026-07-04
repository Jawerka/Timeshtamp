package com.timeshtamp.feature.batch

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timeshtamp.core.domain.BatchResult
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.storage.PhotoProcessingService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
)

@HiltViewModel
class BatchViewModel @Inject constructor(
    private val photoProcessingService: PhotoProcessingService,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BatchUiState())
    val uiState: StateFlow<BatchUiState> = _uiState.asStateFlow()

    fun process(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.processing) return
        viewModelScope.launch {
            _uiState.update { it.copy(processing = true, progress = 0f, result = null) }
            try {
                val result = photoProcessingService.processBatch(
                    uris = uris,
                    baseDateTime = _uiState.value.baseDateTime,
                    source = PhotoSource.IMPORT,
                ) { current, total, _ ->
                    _uiState.update { state -> state.copy(progress = current.toFloat() / total) }
                }
                _uiState.update { it.copy(result = result, progress = 1f) }
            } finally {
                _uiState.update { it.copy(processing = false) }
            }
        }
    }

    fun setBaseDateTime(dateTime: LocalDateTime) {
        _uiState.update { it.copy(baseDateTime = dateTime, stampText = StampFormat.format(dateTime)) }
    }

    fun openDateSheet() = _uiState.update { it.copy(showDateSheet = true, showTimeSheet = false) }
    fun openTimeSheet() = _uiState.update { it.copy(showTimeSheet = true, showDateSheet = false) }
    fun closeSheets() = _uiState.update { it.copy(showDateSheet = false, showTimeSheet = false) }

    fun updateTime(hour: Int, minute: Int, second: Int) {
        val updated = _uiState.value.baseDateTime.withHour(hour).withMinute(minute).withSecond(second)
        _uiState.update {
            it.copy(
                baseDateTime = updated,
                stampText = StampFormat.format(updated),
                showTimeSheet = false,
            )
        }
    }

    fun updateDate(day: Int, month: Int, year: Int) {
        val safeDay = day.coerceIn(1, java.time.LocalDate.of(year, month, 1).lengthOfMonth())
        _uiState.update { state ->
            runCatching {
                val updated = state.baseDateTime.withYear(year).withMonth(month).withDayOfMonth(safeDay)
                state.copy(
                    baseDateTime = updated,
                    stampText = StampFormat.format(updated),
                    showDateSheet = false,
                )
            }.getOrElse { state.copy(showDateSheet = false) }
        }
    }
}
