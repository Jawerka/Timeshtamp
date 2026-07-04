package com.timeshtamp.feature.gallery

import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampAppearanceMerger
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.userMessage
import com.timeshtamp.core.domain.toProcessingError
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.PhotoRepository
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

data class GalleryUiState(
    val photos: List<PhotoRecord> = emptyList(),
    val viewerOpen: Boolean = false,
    val viewerIndex: Int = 0,
    val chromeVisible: Boolean = true,
    val showDateTimeSheet: Boolean = false,
    val showStampStyleSheet: Boolean = false,
    val stampStyleDraft: StampAppearance? = null,
    val showDeleteDialog: Boolean = false,
    val selectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val showBatchDeleteDialog: Boolean = false,
    val isProcessing: Boolean = false,
    val message: String? = null,
) {
    val currentPhoto: PhotoRecord?
        get() = photos.getOrNull(viewerIndex)

    val selectedCount: Int
        get() = selectedIds.size
}

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val photoRepository: PhotoRepository,
    private val photoProcessingService: PhotoProcessingService,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    val photos = photoRepository.observePhotos().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            photos.collect { list ->
                _uiState.update { state ->
                    val photoIds = list.map { it.id }.toSet()
                    val clampedIndex = state.viewerIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
                    val stillOpen = state.viewerOpen && list.isNotEmpty()
                    val prunedSelection = state.selectedIds.intersect(photoIds)
                    state.copy(
                        photos = list,
                        viewerIndex = clampedIndex,
                        viewerOpen = stillOpen,
                        selectedIds = prunedSelection,
                        selectionMode = state.selectionMode && prunedSelection.isNotEmpty(),
                    )
                }
            }
        }
    }

    fun openViewer(photo: PhotoRecord) {
        if (_uiState.value.selectionMode) return
        val index = _uiState.value.photos.indexOfFirst { it.id == photo.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(viewerOpen = true, viewerIndex = index, chromeVisible = true)
        }
    }

    fun closeViewer() {
        _uiState.update {
            it.copy(
                viewerOpen = false,
                showDateTimeSheet = false,
                showStampStyleSheet = false,
                stampStyleDraft = null,
                showDeleteDialog = false,
                chromeVisible = true,
            )
        }
    }

    fun setViewerIndex(index: Int) {
        _uiState.update { it.copy(viewerIndex = index, chromeVisible = true) }
    }

    fun toggleChrome() {
        _uiState.update { it.copy(chromeVisible = !it.chromeVisible) }
    }

    fun enterSelectionMode(photoId: String) {
        _uiState.update {
            it.copy(
                selectionMode = true,
                selectedIds = setOf(photoId),
                viewerOpen = false,
            )
        }
    }

    fun toggleSelection(photoId: String) {
        _uiState.update { state ->
            if (!state.selectionMode) return@update state
            val next = state.selectedIds.toMutableSet()
            if (photoId in next) next.remove(photoId) else next.add(photoId)
            if (next.isEmpty()) {
                state.copy(selectionMode = false, selectedIds = emptySet())
            } else {
                state.copy(selectedIds = next)
            }
        }
    }

    fun exitSelectionMode() {
        _uiState.update {
            it.copy(
                selectionMode = false,
                selectedIds = emptySet(),
                showBatchDeleteDialog = false,
            )
        }
    }

    fun selectAll() {
        _uiState.update { state ->
            state.copy(selectedIds = state.photos.map { it.id }.toSet())
        }
    }

    fun openDateTimeSheet() = _uiState.update {
        it.copy(showDateTimeSheet = true, showStampStyleSheet = false, stampStyleDraft = null)
    }
    fun closeDateTimeSheet() = _uiState.update { it.copy(showDateTimeSheet = false) }

    fun openStampStyleSheet() {
        val photo = _uiState.value.currentPhoto ?: return
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val appearance = StampAppearanceMerger.forRender(photo.stampAppearance, settings.appearance)
            _uiState.update {
                it.copy(
                    showStampStyleSheet = true,
                    showDateTimeSheet = false,
                    stampStyleDraft = appearance,
                )
            }
        }
    }
    fun closeStampStyleSheet() = _uiState.update { it.copy(showStampStyleSheet = false, stampStyleDraft = null) }

    fun updateStampStyleDraft(appearance: StampAppearance) =
        _uiState.update { it.copy(stampStyleDraft = appearance) }

    fun openDeleteDialog() = _uiState.update { it.copy(showDeleteDialog = true) }
    fun closeDeleteDialog() = _uiState.update { it.copy(showDeleteDialog = false) }

    fun openBatchDeleteDialog() {
        if (_uiState.value.selectedIds.isEmpty()) return
        _uiState.update { it.copy(showBatchDeleteDialog = true) }
    }

    fun closeBatchDeleteDialog() = _uiState.update { it.copy(showBatchDeleteDialog = false) }

    fun restamp(hour: Int, minute: Int, second: Int, day: Int, month: Int, year: Int) {
        val selected = _uiState.value.currentPhoto ?: return
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val dt = runCatching {
                    LocalDateTime.of(year, month, day, hour, minute, second)
                }.getOrElse {
                    _uiState.update { it.copy(message = "Некорректная дата") }
                    return@launch
                }
                val appearance = selected.stampAppearance ?: settingsRepository.settings.first().appearance
                val outcome = photoProcessingService.restamp(selected.id, dt, appearance)
                outcome.fold(
                    onSuccess = {
                        _uiState.update {
                            it.copy(
                                showDateTimeSheet = false,
                                message = "Дата обновлена: ${StampFormat.format(dt)}",
                            )
                        }
                    },
                    onFailure = { ex ->
                        _uiState.update { it.copy(message = ex.toProcessingError().userMessage()) }
                    },
                )
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun applyStampStyle() {
        val selected = _uiState.value.currentPhoto ?: return
        val appearance = _uiState.value.stampStyleDraft ?: return
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val dt = TimeAdvance.fromEpochMillis(selected.appliedTimestampMs)
                val outcome = photoProcessingService.restamp(selected.id, dt, appearance)
                outcome.fold(
                    onSuccess = {
                        _uiState.update {
                            it.copy(
                                showStampStyleSheet = false,
                                stampStyleDraft = null,
                                message = "Стиль штампа обновлён",
                            )
                        }
                    },
                    onFailure = { ex ->
                        _uiState.update { it.copy(message = ex.toProcessingError().userMessage()) }
                    },
                )
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun confirmDelete() {
        val selected = _uiState.value.currentPhoto ?: return
        if (_uiState.value.isProcessing) return
        val wasLast = _uiState.value.photos.size <= 1
        val newIndex = (_uiState.value.viewerIndex - 1).coerceAtLeast(0)
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                photoProcessingService.deletePhoto(selected.id)
                _uiState.update {
                    it.copy(
                        showDeleteDialog = false,
                        viewerOpen = !wasLast,
                        viewerIndex = newIndex,
                        message = "Удалено",
                    )
                }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        showDeleteDialog = false,
                        message = ex.toProcessingError().userMessage(),
                    )
                }
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun confirmBatchDelete() {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.isEmpty() || _uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            var deleted = 0
            var failed = 0
            try {
                ids.forEach { id ->
                    try {
                        photoProcessingService.deletePhoto(id)
                        deleted++
                    } catch (_: Exception) {
                        failed++
                    }
                }
                _uiState.update {
                    it.copy(
                        selectionMode = false,
                        selectedIds = emptySet(),
                        showBatchDeleteDialog = false,
                        message = when {
                            failed == 0 -> GalleryLabels.deletedCount(deleted)
                            deleted == 0 -> "Не удалось удалить выбранные фото"
                            else -> "Удалено: $deleted, ошибок: $failed"
                        },
                    )
                }
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun shareIntent(): Intent? {
        val selected = _uiState.value.currentPhoto ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, selected.stampedContentUri.toUri())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareSelectedIntent(): Intent? {
        val state = _uiState.value
        if (state.selectedIds.isEmpty()) return null
        val uris = state.photos
            .filter { it.id in state.selectedIds }
            .map { it.stampedContentUri.toUri() }
        if (uris.isEmpty()) return null
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }
}
