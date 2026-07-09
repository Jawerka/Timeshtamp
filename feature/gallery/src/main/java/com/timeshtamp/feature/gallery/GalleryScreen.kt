package com.timeshtamp.feature.gallery

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.core.ui.components.TimeshtampEmptyState
import com.timeshtamp.core.ui.components.TimeshtampScreenScaffold
import com.timeshtamp.core.ui.components.TimeshtampTopAppBar
import com.timeshtamp.feature.gallery.ui.GalleryViewer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val compressState by viewModel.compressState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var hasMediaReadPermission by remember { mutableStateOf(context.hasMediaReadPermission()) }
    var newAlbumName by rememberSaveable { mutableStateOf("") }
    var renameAlbumName by rememberSaveable { mutableStateOf("") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var albumMenuExpanded by remember { mutableStateOf(false) }
    var selectionMenuExpanded by remember { mutableStateOf(false) }

    fun refreshMediaReadPermission() {
        hasMediaReadPermission = context.hasMediaReadPermission()
    }

    val mediaReadPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        refreshMediaReadPermission()
        if (!result.values.all { it }) {
            scope.launch {
                snackbar.showSnackbar("Нужен доступ к фото для превью и просмотра")
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshMediaReadPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasMediaReadPermission) {
        if (!hasMediaReadPermission) {
            mediaReadPermissionLauncher.launch(mediaReadPermissions())
        }
    }

    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importPhotos(uris)
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(uiState.selectionMode) {
        if (!uiState.selectionMode) {
            selectionMenuExpanded = false
        }
    }

    androidx.activity.compose.BackHandler(enabled = uiState.selectionMode) {
        viewModel.exitSelectionMode()
    }

    androidx.activity.compose.BackHandler(enabled = uiState.inAlbumDetail && !uiState.selectionMode && !uiState.viewerOpen) {
        viewModel.backToAlbums()
    }

    TimeshtampScreenScaffold(
        title = when {
            uiState.selectionMode -> null
            uiState.inAlbumDetail -> uiState.currentAlbumName ?: "Альбом"
            else -> "Галерея"
        },
        subtitle = when {
            uiState.selectionMode -> null
            uiState.inAlbumDetail && uiState.photos.isNotEmpty() ->
                GalleryLabels.photoCount(uiState.photos.size)
            !uiState.inAlbumDetail -> "${uiState.albums.size} альбомов"
            else -> null
        },
        topBar = when {
            uiState.selectionMode -> {
                {
                    TimeshtampTopAppBar(
                        title = GalleryLabels.selectedCount(uiState.selectedCount),
                        subtitle = uiState.currentAlbumName?.let { "Альбом: $it" },
                        navigationIcon = {
                            IconButton(onClick = viewModel::exitSelectionMode) {
                                Icon(Icons.Default.Close, contentDescription = "Отмена")
                            }
                        },
                        actions = {
                            if (uiState.selectedCount < uiState.photos.size) {
                                TextButton(
                                    onClick = viewModel::selectAll,
                                    enabled = !uiState.isProcessing,
                                ) { Text("Все") }
                            }
                            val hasSelection = uiState.selectedCount > 0
                            val actionsEnabled = hasSelection && !uiState.isProcessing
                            Box {
                                IconButton(
                                    onClick = { selectionMenuExpanded = true },
                                    enabled = !uiState.isProcessing,
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Действия")
                                }
                                DropdownMenu(
                                    expanded = selectionMenuExpanded,
                                    onDismissRequest = { selectionMenuExpanded = false },
                                ) {
                                    if (!hasSelection) {
                                        DropdownMenuItem(
                                            text = { Text("Выберите одно или несколько фото") },
                                            onClick = { selectionMenuExpanded = false },
                                            enabled = false,
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Сжать") },
                                        onClick = {
                                            selectionMenuExpanded = false
                                            if (context.hasMediaReadPermission()) {
                                                viewModel.openBatchCompressDialog()
                                            } else {
                                                scope.launch {
                                                    snackbar.showSnackbar("Нужен доступ к фото для сжатия")
                                                }
                                                mediaReadPermissionLauncher.launch(mediaReadPermissions())
                                            }
                                        },
                                        enabled = actionsEnabled,
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Compress, contentDescription = null)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Экспорт в PDF") },
                                        onClick = {
                                            selectionMenuExpanded = false
                                            if (context.hasMediaReadPermission()) {
                                                viewModel.exportSelectedToPdf { intent ->
                                                    context.startActivity(Intent.createChooser(intent, "Поделиться"))
                                                }
                                            } else {
                                                scope.launch {
                                                    snackbar.showSnackbar("Нужен доступ к фото для экспорта PDF")
                                                }
                                                mediaReadPermissionLauncher.launch(mediaReadPermissions())
                                            }
                                        },
                                        enabled = actionsEnabled,
                                        leadingIcon = {
                                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Поделиться") },
                                        onClick = {
                                            selectionMenuExpanded = false
                                            viewModel.shareSelectedIntent()?.let {
                                                context.startActivity(Intent.createChooser(it, "Поделиться"))
                                            }
                                        },
                                        enabled = actionsEnabled,
                                        leadingIcon = {
                                            Icon(Icons.Default.Share, contentDescription = null)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Удалить",
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            selectionMenuExpanded = false
                                            viewModel.openBatchDeleteDialog()
                                        },
                                        enabled = actionsEnabled,
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            }
            uiState.inAlbumDetail -> {
                {
                    TimeshtampTopAppBar(
                        title = uiState.currentAlbumName ?: "Альбом",
                        navigationIcon = {
                            IconButton(onClick = viewModel::backToAlbums) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                            }
                        },
                        actions = {
                            Box {
                                IconButton(onClick = { sortMenuExpanded = true }) {
                                    Icon(Icons.Default.Sort, contentDescription = "Сортировка")
                                }
                                SortDropdownMenu(
                                    expanded = sortMenuExpanded,
                                    current = uiState.sortMode,
                                    onDismiss = { sortMenuExpanded = false },
                                    onSelect = {
                                        viewModel.setSortMode(it)
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                            IconButton(
                                onClick = viewModel::openRenameConfirm,
                                enabled = uiState.photos.isNotEmpty() && !uiState.isProcessing,
                            ) {
                                Text("01…", style = MaterialTheme.typography.labelLarge)
                            }
                            Box {
                                IconButton(onClick = { albumMenuExpanded = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Ещё")
                                }
                                DropdownMenu(
                                    expanded = albumMenuExpanded,
                                    onDismissRequest = { albumMenuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Выбрать фото") },
                                        onClick = {
                                            albumMenuExpanded = false
                                            viewModel.startPhotoSelection()
                                        },
                                        enabled = uiState.photos.isNotEmpty() && !uiState.isProcessing,
                                    )
                                    if (uiState.currentAlbumId != AlbumDefaults.ID) {
                                        DropdownMenuItem(
                                            text = { Text("Переименовать альбом") },
                                            onClick = {
                                                albumMenuExpanded = false
                                                renameAlbumName = uiState.currentAlbumName.orEmpty()
                                                viewModel.openRenameAlbumDialog()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Удалить альбом") },
                                            onClick = {
                                                albumMenuExpanded = false
                                                viewModel.openDeleteAlbumDialog()
                                            },
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
            else -> null
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!uiState.selectionMode) {
                when {
                    uiState.inAlbumDetail -> {
                        FloatingActionButton(
                            onClick = {
                                importPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Импорт в альбом")
                        }
                    }
                    !uiState.inAlbumDetail -> {
                        FloatingActionButton(onClick = viewModel::openCreateAlbumDialog) {
                            Icon(Icons.Default.Add, contentDescription = "Создать альбом")
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (!uiState.inAlbumDetail) {
            AlbumListContent(
                albums = uiState.albums,
                padding = padding,
                onAlbumClick = viewModel::openAlbum,
            )
        } else if (uiState.photos.isEmpty()) {
            TimeshtampEmptyState(
                icon = Icons.Outlined.PhotoLibrary,
                title = "Альбом пуст",
                message = "Импортируйте фото кнопкой + внизу справа",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = TimeshtampDimens.gridMinCell),
                contentPadding = PaddingValues(
                    start = TimeshtampDimens.screenHorizontal,
                    end = TimeshtampDimens.screenHorizontal,
                    top = padding.calculateTopPadding() + TimeshtampDimens.chipSpacing,
                    bottom = padding.calculateBottomPadding() + TimeshtampDimens.sectionInnerSpacing,
                ),
                horizontalArrangement = Arrangement.spacedBy(TimeshtampDimens.gridSpacing),
                verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.gridSpacing),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(uiState.photos, key = { it.id }) { photo ->
                    val selected = photo.id in uiState.selectedIds
                    GalleryThumbnail(
                        photo = photo,
                        selectionMode = uiState.selectionMode,
                        selected = selected,
                        onClick = {
                            if (uiState.selectionMode) {
                                viewModel.toggleSelection(photo.id)
                            } else {
                                viewModel.openViewer(photo)
                            }
                        },
                        onLongClick = { viewModel.enterSelectionMode(photo.id) },
                    )
                }
            }
        }
    }

    if (uiState.showBatchDeleteDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeBatchDeleteDialog,
            title = { Text("Удалить выбранные фото?") },
            text = {
                Text(
                    "${uiState.selectedCount} ${GalleryLabels.deleteConfirmWord(uiState.selectedCount)} " +
                        "будут удалены из галереи Timeshtamp.",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmBatchDelete) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeBatchDeleteDialog) { Text("Отмена") }
            },
        )
    }

    if (uiState.showRenameConfirm) {
        val isDefaultAlbum = uiState.currentAlbumId == AlbumDefaults.ID
        val albumName = uiState.currentAlbumName.orEmpty()
        AlertDialog(
            onDismissRequest = viewModel::closeRenameConfirm,
            title = { Text("Переименовать по порядку?") },
            text = {
                Text(
                    if (isDefaultAlbum) {
                        "Файлы будут переименованы в 01.jpg, 02.jpg, … по текущей сортировке " +
                            "(${sortModeLabel(uiState.sortMode)})."
                    } else {
                        "Файлы будут переименованы в $albumName-01.jpg, $albumName-02.jpg, … " +
                            "по текущей сортировке (${sortModeLabel(uiState.sortMode)})."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (context.hasMediaReadPermission()) {
                            viewModel.confirmRenameByOrder()
                        } else {
                            scope.launch {
                                snackbar.showSnackbar("Нужен доступ к фото для переименования")
                            }
                            mediaReadPermissionLauncher.launch(mediaReadPermissions())
                        }
                    },
                ) { Text("Переименовать") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeRenameConfirm) { Text("Отмена") }
            },
        )
    }

    if (uiState.showRenameAlbumDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeRenameAlbumDialog,
            title = { Text("Переименовать альбом") },
            text = {
                OutlinedTextField(
                    value = renameAlbumName,
                    onValueChange = { renameAlbumName = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmRenameAlbum(renameAlbumName)
                        renameAlbumName = ""
                    },
                    enabled = renameAlbumName.isNotBlank(),
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeRenameAlbumDialog) { Text("Отмена") }
            },
        )
    }

    if (uiState.showCreateAlbumDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeCreateAlbumDialog,
            title = { Text("Новый альбом") },
            text = {
                OutlinedTextField(
                    value = newAlbumName,
                    onValueChange = { newAlbumName = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createAlbum(newAlbumName)
                        newAlbumName = ""
                    },
                    enabled = newAlbumName.isNotBlank(),
                ) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeCreateAlbumDialog) { Text("Отмена") }
            },
        )
    }

    if (uiState.showBatchCompressDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeBatchCompressDialog,
            title = { Text("Сжать выбранные фото?") },
            text = {
                Text(
                    "${uiState.selectedCount} ${GalleryLabels.deleteConfirmWord(uiState.selectedCount)} " +
                        "будут перештампованы и сжаты по настройкам " +
                        "(${StampCompressionSettings.formatMegapixels(settings.compression.targetMegapixels)}, " +
                        "${StampCompressionSettings.formatSizeKb(settings.compression.targetSizeKb)}). " +
                        "Оригиналы не изменятся.",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmBatchCompress) { Text("Сжать") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeBatchCompressDialog) { Text("Отмена") }
            },
        )
    }

    if (compressState.visible) {
        CompressProgressDialog(
            state = compressState,
            onCancel = viewModel::cancelCompress,
            onDismiss = viewModel::dismissCompressResult,
        )
    }

    if (uiState.showDeleteAlbumDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeDeleteAlbumDialog,
            title = { Text("Удалить альбом?") },
            text = { Text("Все фото в альбоме будут удалены безвозвратно.") },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteAlbum) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeDeleteAlbumDialog) { Text("Отмена") }
            },
        )
    }

    if (uiState.viewerOpen && uiState.photos.isNotEmpty()) {
        GalleryViewer(
            photos = uiState.photos,
            initialIndex = uiState.viewerIndex,
            chromeVisible = uiState.chromeVisible,
            showDateTimeSheet = uiState.showDateTimeSheet,
            showStampStyleSheet = uiState.showStampStyleSheet,
            stampStyleDraft = uiState.stampStyleDraft,
            showDeleteDialog = uiState.showDeleteDialog,
            isProcessing = uiState.isProcessing,
            onIndexChanged = viewModel::setViewerIndex,
            onToggleChrome = viewModel::toggleChrome,
            onClose = viewModel::closeViewer,
            onShare = {
                viewModel.shareIntent()?.let {
                    context.startActivity(Intent.createChooser(it, "Поделиться"))
                }
            },
            onCompress = {
                if (context.hasMediaReadPermission()) {
                    viewModel.compressCurrentPhoto()
                } else {
                    scope.launch {
                        snackbar.showSnackbar("Нужен доступ к фото для сжатия")
                    }
                    mediaReadPermissionLauncher.launch(mediaReadPermissions())
                }
            },
            onOpenDateTime = viewModel::openDateTimeSheet,
            onCloseDateTime = viewModel::closeDateTimeSheet,
            onRestamp = viewModel::restamp,
            onOpenStampStyle = viewModel::openStampStyleSheet,
            onCloseStampStyle = viewModel::closeStampStyleSheet,
            onStampStyleChange = viewModel::updateStampStyleDraft,
            onApplyStampStyle = viewModel::applyStampStyle,
            onOpenDelete = viewModel::openDeleteDialog,
            onCloseDelete = viewModel::closeDeleteDialog,
            onConfirmDelete = viewModel::confirmDelete,
        )
    }
}

@Composable
private fun AlbumListContent(
    albums: List<AlbumWithCount>,
    padding: PaddingValues,
    onAlbumClick: (String) -> Unit,
) {
    if (albums.isEmpty()) {
        TimeshtampEmptyState(
            icon = Icons.Default.Folder,
            title = "Нет альбомов",
            message = "Создайте альбом кнопкой +",
            modifier = Modifier.padding(padding),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(
            start = TimeshtampDimens.screenHorizontal,
            end = TimeshtampDimens.screenHorizontal,
            top = padding.calculateTopPadding() + TimeshtampDimens.chipSpacing,
            bottom = padding.calculateBottomPadding() + TimeshtampDimens.sectionInnerSpacing,
        ),
        horizontalArrangement = Arrangement.spacedBy(TimeshtampDimens.gridSpacing),
        verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.gridSpacing),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(albums, key = { it.album.id }) { item ->
            Surface(
                modifier = Modifier
                    .aspectRatio(1.2f)
                    .clip(RoundedCornerShape(TimeshtampDimens.thumbnailRadius))
                    .clickable { onAlbumClick(item.album.id) },
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(TimeshtampDimens.sectionInnerSpacing),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = item.album.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = GalleryLabels.photoCount(item.photoCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortDropdownMenu(
    expanded: Boolean,
    current: GallerySortMode,
    onDismiss: () -> Unit,
    onSelect: (GallerySortMode) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        GallerySortMode.entries.forEach { mode ->
            DropdownMenuItem(
                text = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mode == current) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Text(sortModeLabel(mode))
                    }
                },
                onClick = { onSelect(mode) },
            )
        }
    }
}

private fun sortModeLabel(mode: GallerySortMode): String = when (mode) {
    GallerySortMode.ASSIGNED_DESC -> "Время штампа (новые)"
    GallerySortMode.ASSIGNED_ASC -> "Время штампа (старые)"
    GallerySortMode.CAPTURED_DESC -> "Реальное время (новые)"
    GallerySortMode.CAPTURED_ASC -> "Реальное время (старые)"
}

@Composable
private fun CompressProgressDialog(
    state: CompressUiState,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.running) onDismiss() },
        title = {
            Text(if (state.running) "Сжимаем…" else "Сжатие завершено")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                if (state.running) {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Сжато ${state.current} из ${state.total}")
                } else {
                    Text(state.message.orEmpty())
                    if (state.failureCount > 0) {
                        Text(
                            "Ошибок: ${state.failureCount}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (state.running) {
                TextButton(onClick = onCancel) { Text("Отмена") }
            } else {
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryThumbnail(
    photo: PhotoRecord,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val stamp = StampFormat.format(TimeAdvance.fromEpochMillis(photo.appliedTimestampMs))

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(TimeshtampDimens.thumbnailRadius))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(photo.stampedContentUri.toUri())
                .crossfade(true)
                .build(),
            contentDescription = stamp,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (selectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                        } else {
                            Color.Black.copy(alpha = 0.28f)
                        },
                    ),
            )
            SelectionBadge(
                selected = selected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            )
        }

        if (!selectionMode || !selected) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        ),
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stamp,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SelectionBadge(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(24.dp),
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.White.copy(alpha = 0.9f)
        },
        border = if (selected) {
            null
        } else {
            androidx.compose.foundation.BorderStroke(1.5.dp, Color.White)
        },
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
