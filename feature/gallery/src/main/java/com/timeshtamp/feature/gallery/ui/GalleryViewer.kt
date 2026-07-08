package com.timeshtamp.feature.gallery.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import coil.request.ImageRequest
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.ui.TimeshtampColors
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.feature.camera.ui.DateWheelSheet
import com.timeshtamp.feature.camera.ui.TimeWheelSheet
import com.timeshtamp.feature.gallery.StampedImageInfo
import com.timeshtamp.feature.gallery.loadStampedImageInfo
import com.timeshtamp.feature.settings.ui.StampStyleSection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged

private val captureFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale("ru"))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun GalleryViewer(
    photos: List<PhotoRecord>,
    initialIndex: Int,
    chromeVisible: Boolean,
    showDateTimeSheet: Boolean,
    showStampStyleSheet: Boolean,
    stampStyleDraft: StampAppearance?,
    showDeleteDialog: Boolean,
    isProcessing: Boolean = false,
    onIndexChanged: (Int) -> Unit,
    onToggleChrome: () -> Unit,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onCompress: () -> Unit,
    onOpenDateTime: () -> Unit,
    onCloseDateTime: () -> Unit,
    onRestamp: (hour: Int, minute: Int, second: Int, day: Int, month: Int, year: Int) -> Unit,
    onOpenStampStyle: () -> Unit,
    onCloseStampStyle: () -> Unit,
    onStampStyleChange: (StampAppearance) -> Unit,
    onApplyStampStyle: () -> Unit,
    onOpenDelete: () -> Unit,
    onCloseDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    if (photos.isEmpty()) return

    val safeIndex = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = safeIndex,
        pageCount = { photos.size },
    )
    var zoomed by remember { mutableStateOf(false) }

    LaunchedEffect(safeIndex) {
        if (pagerState.currentPage != safeIndex) {
            pagerState.scrollToPage(safeIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                zoomed = false
                onIndexChanged(page)
            }
    }

    BackHandler {
        when {
            showStampStyleSheet -> onCloseStampStyle()
            showDateTimeSheet -> onCloseDateTime()
            else -> onClose()
        }
    }

    val overlayOpen = showDateTimeSheet || showStampStyleSheet

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = !zoomed,
                key = { page -> photos[page].id },
            ) { page ->
                val photo = photos[page]
                ZoomableImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(photo.stampedContentUri.toUri())
                        .crossfade(true)
                        .build(),
                    contentDescription = StampFormat.format(TimeAdvance.fromEpochMillis(photo.appliedTimestampMs)),
                    onTap = onToggleChrome,
                    onZoomChanged = { zoomed = it },
                )
            }

            AnimatedVisibility(
                visible = chromeVisible && !overlayOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                ViewerTopBar(
                    index = pagerState.currentPage,
                    total = photos.size,
                    actionsEnabled = !isProcessing,
                    onClose = onClose,
                    onShare = onShare,
                    onCompress = onCompress,
                    onOpenDateTime = onOpenDateTime,
                    onOpenStampStyle = onOpenStampStyle,
                    onOpenDelete = onOpenDelete,
                )
            }

            AnimatedVisibility(
                visible = chromeVisible && !overlayOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                val photo = photos[pagerState.currentPage]
                ViewerBottomBar(photo = photo)
            }

            if (showDateTimeSheet) {
                ViewerDateTimeOverlay(
                    photo = photos[pagerState.currentPage],
                    onClose = onCloseDateTime,
                    onRestamp = onRestamp,
                )
            }

            if (showStampStyleSheet && stampStyleDraft != null) {
                ViewerStampStyleOverlay(
                    appearance = stampStyleDraft,
                    onClose = onCloseStampStyle,
                    onAppearanceChange = onStampStyleChange,
                    onApply = onApplyStampStyle,
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onCloseDelete,
            title = { Text("Удалить фото?") },
            text = { Text("Файл будет удалён из галереи Timeshtamp.") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseDelete) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun ViewerDateTimeOverlay(
    photo: PhotoRecord,
    onClose: () -> Unit,
    onRestamp: (hour: Int, minute: Int, second: Int, day: Int, month: Int, year: Int) -> Unit,
) {
    val dt = TimeAdvance.fromEpochMillis(photo.appliedTimestampMs)
    var restampStep by remember(photo.id) { mutableStateOf(RestampStep.DATE) }
    var day by remember(photo.id) { mutableStateOf(dt.dayOfMonth) }
    var month by remember(photo.id) { mutableStateOf(dt.monthValue) }
    var year by remember(photo.id) { mutableStateOf(dt.year) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable {
                    restampStep = RestampStep.DATE
                    onClose()
                },
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            when (restampStep) {
                RestampStep.DATE -> DateWheelSheet(
                    day = day,
                    month = month,
                    year = year,
                    onConfirm = { d, m, y ->
                        day = d
                        month = m
                        year = y
                        restampStep = RestampStep.TIME
                    },
                )
                RestampStep.TIME -> TimeWheelSheet(
                    hour = dt.hour,
                    minute = dt.minute,
                    second = dt.second,
                    onConfirm = { h, mi, s ->
                        onRestamp(h, mi, s, day, month, year)
                        restampStep = RestampStep.DATE
                    },
                )
            }
        }
    }
}

private enum class RestampStep { DATE, TIME }

@Composable
private fun ViewerStampStyleOverlay(
    appearance: StampAppearance,
    onClose: () -> Unit,
    onAppearanceChange: (StampAppearance) -> Unit,
    onApply: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onClose),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Стиль штампа",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                StampStyleSection(
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                )
                Button(
                    onClick = onApply,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Применить")
                }
            }
        }
    }
}

@Composable
private fun ViewerTopBar(
    index: Int,
    total: Int,
    actionsEnabled: Boolean,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onCompress: () -> Unit,
    onOpenDateTime: () -> Unit,
    onOpenStampStyle: () -> Unit,
    onOpenDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TimeshtampColors.mediaScrim, Color.Transparent),
                ),
            )
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = TimeshtampDimens.chipSpacing,
                    vertical = TimeshtampDimens.chipSpacing,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = TimeshtampColors.mediaOnScrim,
                )
            }
            Text(
                text = "${index + 1} / $total",
                color = TimeshtampColors.mediaOnScrim,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )
            IconButton(onClick = onOpenDateTime, enabled = actionsEnabled) {
                Icon(
                    Icons.Outlined.EditCalendar,
                    contentDescription = "Дата и время",
                    tint = TimeshtampColors.mediaOnScrim,
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    enabled = actionsEnabled,
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Ещё",
                        tint = TimeshtampColors.mediaOnScrim,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Стиль штампа") },
                        onClick = {
                            menuExpanded = false
                            onOpenStampStyle()
                        },
                        enabled = actionsEnabled,
                        leadingIcon = {
                            Icon(Icons.Outlined.Palette, contentDescription = null)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Сжать") },
                        onClick = {
                            menuExpanded = false
                            onCompress()
                        },
                        enabled = actionsEnabled,
                        leadingIcon = {
                            Icon(Icons.Outlined.Compress, contentDescription = null)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Поделиться") },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        },
                        enabled = actionsEnabled,
                        leadingIcon = {
                            Icon(Icons.Outlined.Share, contentDescription = null)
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
                            menuExpanded = false
                            onOpenDelete()
                        },
                        enabled = actionsEnabled,
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerBottomBar(photo: PhotoRecord) {
    val stampDt = TimeAdvance.fromEpochMillis(photo.appliedTimestampMs)
    val realMs = photo.capturedAtMs ?: photo.createdAtMs
    val capturedAt = Instant.ofEpochMilli(realMs)
        .atZone(ZoneId.systemDefault())
        .format(captureFormatter)
    val context = LocalContext.current
    var stampedInfo by remember(photo.id, photo.stampedContentUri) {
        mutableStateOf<StampedImageInfo?>(null)
    }

    LaunchedEffect(photo.id, photo.stampedContentUri) {
        stampedInfo = loadStampedImageInfo(context, photo.stampedContentUri)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                ),
            )
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Штамп: ${StampFormat.format(stampDt)}",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            stampedInfo?.let { info ->
                Text(
                    text = "${info.width}×${info.height} · " +
                        StampCompressionSettings.formatOutputSize(info.bytes.toInt()),
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SourceBadge(source = photo.source)
                Text(
                    text = "Реальное: $capturedAt",
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SourceBadge(source: PhotoSource) {
    val label = when (source) {
        PhotoSource.CAMERA -> "Камера"
        PhotoSource.IMPORT -> "Импорт"
        PhotoSource.SHARE -> "Поделились"
    }
    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
