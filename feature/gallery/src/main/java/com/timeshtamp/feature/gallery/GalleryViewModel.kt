package com.timeshtamp.feature.gallery

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampAppearanceMerger
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.toProcessingError
import com.timeshtamp.core.domain.userMessage
import com.timeshtamp.core.storage.AlbumRepository
import com.timeshtamp.core.storage.BatchCompressResult
import com.timeshtamp.core.storage.CompressStampResult
import com.timeshtamp.core.storage.PhotoPdfExporter
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.PhotoRenameService
import com.timeshtamp.core.storage.PhotoRepository
import com.timeshtamp.core.storage.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlbumWithCount(
    val album: Album,
    val photoCount: Int,
)

data class GalleryUiState(
    val photos: List<PhotoRecord> = emptyList(),
    val albums: List<AlbumWithCount> = emptyList(),
    val currentAlbumId: String? = null,
    val currentAlbumName: String? = null,
    val sortMode: GallerySortMode = GallerySortMode.ASSIGNED_DESC,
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
    val showBatchCompressDialog: Boolean = false,
    val showRenameConfirm: Boolean = false,
    val showRenameAlbumDialog: Boolean = false,
    val showCreateAlbumDialog: Boolean = false,
    val showDeleteAlbumDialog: Boolean = false,
    val isProcessing: Boolean = false,
    val message: String? = null,
) {
    val currentPhoto: PhotoRecord?
        get() = photos.getOrNull(viewerIndex)

    val selectedCount: Int
        get() = selectedIds.size

    val inAlbumDetail: Boolean
        get() = currentAlbumId != null
}

data class CompressUiState(
    val visible: Boolean = false,
    val running: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val finished: Boolean = false,
    val message: String? = null,
    val failureCount: Int = 0,
) {
    val progress: Float
        get() = if (total == 0) 0f else current.toFloat() / total
}

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val photoRepository: PhotoRepository,
    private val photoProcessingService: PhotoProcessingService,
    private val photoRenameService: PhotoRenameService,
    private val photoPdfExporter: PhotoPdfExporter,
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    private val _compressState = MutableStateFlow(CompressUiState())
    val compressState: StateFlow<CompressUiState> = _compressState.asStateFlow()

    private val currentAlbumId = MutableStateFlow<String?>(null)
    private var photosJob: Job? = null
    private var compressJob: Job? = null

    val sortMode = settingsRepository.gallerySortMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GallerySortMode.ASSIGNED_DESC,
    )

    val settings = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StampSettings(),
    )

    init {
        viewModelScope.launch {
            albumRepository.ensureDefaultAlbum()
        }
        viewModelScope.launch {
            combine(
                albumRepository.observeAlbums(),
                photoRepository.observePhotos(),
            ) { albums, photos ->
                albums.map { album ->
                    AlbumWithCount(album, photos.count { it.albumId == album.id })
                }
            }.collect { albumsWithCount ->
                _uiState.update { it.copy(albums = albumsWithCount) }
            }
        }
        viewModelScope.launch {
            sortMode.collect { mode ->
                _uiState.update { it.copy(sortMode = mode) }
            }
        }
        viewModelScope.launch {
            currentAlbumId.collect { albumId ->
                photosJob?.cancel()
                if (albumId == null) {
                    _uiState.update {
                        it.copy(
                            currentAlbumId = null,
                            currentAlbumName = null,
                            photos = emptyList(),
                            viewerOpen = false,
                            selectionMode = false,
                            selectedIds = emptySet(),
                        )
                    }
                } else {
                    val album = albumRepository.getAlbum(albumId)
                    _uiState.update {
                        it.copy(
                            currentAlbumId = albumId,
                            currentAlbumName = album?.name,
                        )
                    }
                    photosJob = launch {
                        photoRepository.observePhotosInAlbum(albumId).collect { list ->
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
            }
        }
    }

    fun openAlbum(albumId: String) {
        currentAlbumId.value = albumId
    }

    fun backToAlbums() {
        currentAlbumId.value = null
    }

    fun openCreateAlbumDialog() = _uiState.update { it.copy(showCreateAlbumDialog = true) }
    fun closeCreateAlbumDialog() = _uiState.update { it.copy(showCreateAlbumDialog = false) }

    fun createAlbum(name: String) {
        viewModelScope.launch {
            runCatching {
                albumRepository.createAlbum(name)
            }.fold(
                onSuccess = { album ->
                    _uiState.update {
                        it.copy(showCreateAlbumDialog = false, message = "Альбом «${album.name}» создан")
                    }
                },
                onFailure = { ex ->
                    _uiState.update { it.copy(message = ex.message ?: "Не удалось создать альбом") }
                },
            )
        }
    }

    fun openDeleteAlbumDialog() = _uiState.update { it.copy(showDeleteAlbumDialog = true) }
    fun closeDeleteAlbumDialog() = _uiState.update { it.copy(showDeleteAlbumDialog = false) }

    fun openRenameAlbumDialog() {
        if (_uiState.value.currentAlbumId == AlbumDefaults.ID) return
        _uiState.update { it.copy(showRenameAlbumDialog = true) }
    }

    fun closeRenameAlbumDialog() = _uiState.update { it.copy(showRenameAlbumDialog = false) }

    fun confirmRenameAlbum(name: String) {
        val albumId = _uiState.value.currentAlbumId ?: return
        if (albumId == AlbumDefaults.ID || _uiState.value.isProcessing) return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                albumRepository.renameAlbum(albumId, trimmed)
            }.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            showRenameAlbumDialog = false,
                            currentAlbumName = trimmed,
                            message = "Альбом переименован",
                        )
                    }
                },
                onFailure = { ex ->
                    _uiState.update {
                        it.copy(message = ex.message ?: "Не удалось переименовать альбом")
                    }
                },
            )
        }
    }

    fun confirmDeleteAlbum() {
        val albumId = _uiState.value.currentAlbumId ?: return
        if (albumId == AlbumDefaults.ID || _uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val photos = photoRepository.getPhotosInAlbum(albumId, _uiState.value.sortMode)
                photos.forEach { photo ->
                    runCatching { photoProcessingService.deletePhoto(photo.id) }
                }
                albumRepository.deleteAlbum(albumId)
                _uiState.update {
                    it.copy(showDeleteAlbumDialog = false, message = "Альбом удалён")
                }
                backToAlbums()
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun setSortMode(mode: GallerySortMode) {
        viewModelScope.launch {
            settingsRepository.setGallerySortMode(mode)
        }
    }

    fun openRenameConfirm() = _uiState.update { it.copy(showRenameConfirm = true) }
    fun closeRenameConfirm() = _uiState.update { it.copy(showRenameConfirm = false) }

    fun confirmRenameByOrder() {
        val photos = _uiState.value.photos
        val albumName = _uiState.value.currentAlbumName.orEmpty()
        val isDefaultAlbum = _uiState.value.currentAlbumId == AlbumDefaults.ID
        if (photos.isEmpty() || _uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, showRenameConfirm = false) }
            try {
                val outcome = photoRenameService.renameBySortOrder(
                    photos = photos,
                    sortMode = _uiState.value.sortMode,
                    albumName = albumName,
                    isDefaultAlbum = isDefaultAlbum,
                )
                outcome.fold(
                    onSuccess = { count ->
                        _uiState.update { it.copy(message = "Переименовано файлов: $count") }
                    },
                    onFailure = { ex ->
                        _uiState.update { it.copy(message = ex.message ?: "Ошибка переименования") }
                    },
                )
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun importPhotos(uris: List<Uri>) {
        val albumId = _uiState.value.currentAlbumId ?: return
        if (uris.isEmpty() || _uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val baseDateTime = settingsRepository.lastStampDateTime.first() ?: LocalDateTime.now()
                val result = photoProcessingService.processBatch(
                    uris = uris,
                    baseDateTime = baseDateTime,
                    source = PhotoSource.IMPORT,
                    albumId = albumId,
                )
                _uiState.update {
                    it.copy(message = "Импорт: успешно ${result.successCount}, ошибок ${result.failureCount}")
                }
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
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

    fun startPhotoSelection() {
        if (!_uiState.value.inAlbumDetail || _uiState.value.photos.isEmpty()) return
        _uiState.update {
            it.copy(
                selectionMode = true,
                selectedIds = emptySet(),
                viewerOpen = false,
                showBatchDeleteDialog = false,
                showBatchCompressDialog = false,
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
                showBatchCompressDialog = false,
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

    fun openBatchCompressDialog() {
        if (_uiState.value.selectedIds.isEmpty()) return
        _uiState.update { it.copy(showBatchCompressDialog = true) }
    }

    fun closeBatchCompressDialog() = _uiState.update { it.copy(showBatchCompressDialog = false) }

    fun confirmBatchCompress() {
        val ids = _uiState.value.photos
            .filter { it.id in _uiState.value.selectedIds }
            .map { it.id }
        if (ids.isEmpty() || _uiState.value.isProcessing) return
        compressJob?.cancel()
        compressJob = viewModelScope.launch {
            _compressState.value = CompressUiState(visible = true, running = true, total = ids.size)
            _uiState.update { it.copy(isProcessing = true, showBatchCompressDialog = false) }
            try {
                val result = photoProcessingService.compressStampedPhotos(
                    photoIds = ids,
                    shouldContinue = { isActive },
                    onProgress = { progress ->
                        _compressState.update {
                            it.copy(
                                current = progress.current,
                                total = progress.total,
                                running = true,
                            )
                        }
                    },
                )
                val message = buildBatchCompressMessage(result)
                _compressState.value = CompressUiState(
                    visible = true,
                    running = false,
                    current = ids.size,
                    total = ids.size,
                    finished = true,
                    message = message,
                    failureCount = result.failureCount,
                )
                _uiState.update {
                    it.copy(
                        selectionMode = false,
                        selectedIds = emptySet(),
                        message = message,
                    )
                }
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun compressCurrentPhoto() {
        val photo = _uiState.value.currentPhoto ?: return
        if (_uiState.value.isProcessing) return
        compressJob?.cancel()
        compressJob = viewModelScope.launch {
            _compressState.value = CompressUiState(visible = true, running = true, total = 1)
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val settings = settingsRepository.settings.first()
                val outcome = photoProcessingService.compressStampedPhoto(photo.id)
                val message = outcome.fold(
                    onSuccess = { result -> formatCompressResultMessage(result, settings.compression.targetSizeKb) },
                    onFailure = { ex -> ex.toProcessingError().userMessage() },
                )
                _compressState.value = CompressUiState(
                    visible = true,
                    running = false,
                    current = 1,
                    total = 1,
                    finished = true,
                    message = message,
                    failureCount = if (outcome.isFailure) 1 else 0,
                )
                if (outcome.isSuccess) {
                    _uiState.update { it.copy(message = message) }
                } else {
                    _uiState.update { it.copy(message = message) }
                }
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun cancelCompress() {
        compressJob?.cancel()
        compressJob = null
        _compressState.update {
            it.copy(
                running = false,
                finished = true,
                message = "Сжатие отменено",
            )
        }
        _uiState.update { it.copy(isProcessing = false) }
    }

    fun dismissCompressResult() {
        _compressState.value = CompressUiState()
    }

    private fun buildBatchCompressMessage(result: BatchCompressResult): String {
        return when {
            result.successCount == 0 && result.failureCount > 0 -> "Не удалось сжать выбранные фото"
            result.failureCount == 0 && result.overLimitCount == 0 -> "Сжато: ${result.successCount}"
            result.failureCount == 0 -> "Сжато: ${result.successCount} (${result.overLimitCount} выше лимита)"
            else -> "Сжато: ${result.successCount}, ошибок: ${result.failureCount}"
        }
    }

    private fun formatCompressResultMessage(result: CompressStampResult, targetSizeKb: Int): String {
        return if (result.targetMet) {
            StampCompressionSettings.formatSummary(result.outputMegapixels, result.outputBytes)
        } else {
            StampCompressionSettings.formatSummaryWithLimitWarning(
                megapixels = result.outputMegapixels,
                bytes = result.outputBytes,
                targetSizeKb = targetSizeKb,
            )
        }
    }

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

    fun exportSelectedToPdf(onShareReady: (Intent) -> Unit) {
        val state = _uiState.value
        if (state.selectedIds.isEmpty() || state.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, message = "Собираем PDF…") }
            try {
                val ordered = state.photos.filter { it.id in state.selectedIds }
                val outcome = photoPdfExporter.export(ordered, state.currentAlbumName)
                outcome.fold(
                    onSuccess = { saved ->
                        _uiState.update {
                            it.copy(message = "PDF сохранён: Downloads/Timeshtamp/${saved.displayName}")
                        }
                        onShareReady(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, saved.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            },
                        )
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

    fun consumeMessage() = _uiState.update { it.copy(message = null) }
}
