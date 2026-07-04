package com.timeshtamp.feature.gallery

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    BackHandler(enabled = uiState.selectionMode) {
        viewModel.exitSelectionMode()
    }

    TimeshtampScreenScaffold(
        title = if (!uiState.selectionMode) "Галерея" else null,
        subtitle = if (!uiState.selectionMode && uiState.photos.isNotEmpty()) {
            GalleryLabels.photoCount(uiState.photos.size)
        } else {
            null
        },
        topBar = if (uiState.selectionMode) {
            {
                TimeshtampTopAppBar(
                    title = GalleryLabels.selectedCount(uiState.selectedCount),
                    navigationIcon = {
                        IconButton(onClick = viewModel::exitSelectionMode) {
                            Icon(Icons.Default.Close, contentDescription = "Отмена")
                        }
                    },
                    actions = {
                        if (uiState.selectedCount < uiState.photos.size) {
                            TextButton(onClick = viewModel::selectAll) {
                                Text("Все")
                            }
                        }
                        IconButton(
                            onClick = {
                                viewModel.shareSelectedIntent()?.let {
                                    context.startActivity(Intent.createChooser(it, "Поделиться"))
                                }
                            },
                            enabled = uiState.selectedCount > 0,
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Поделиться")
                        }
                        IconButton(
                            onClick = viewModel::openBatchDeleteDialog,
                            enabled = uiState.selectedCount > 0,
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Удалить",
                                tint = if (uiState.selectedCount > 0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                            )
                        }
                    },
                )
            }
        } else {
            null
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (uiState.photos.isEmpty()) {
            TimeshtampEmptyState(
                icon = Icons.Outlined.PhotoLibrary,
                title = "Пока нет фото",
                message = "Снимки с штампом появятся здесь после съёмки или импорта",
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
                .data(photo.stampedContentUri)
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
