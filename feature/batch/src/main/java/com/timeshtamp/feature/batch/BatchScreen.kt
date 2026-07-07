package com.timeshtamp.feature.batch

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.core.ui.components.DateTimeStampField
import com.timeshtamp.core.ui.components.TimeshtampProgressBlock
import com.timeshtamp.core.ui.components.TimeshtampScreenScaffold
import com.timeshtamp.core.ui.components.TimeshtampScrollColumn
import com.timeshtamp.core.ui.components.TimeshtampSectionCard
import com.timeshtamp.core.ui.components.TimeshtampSectionHeader
import com.timeshtamp.feature.camera.ui.DateWheelSheet
import com.timeshtamp.feature.camera.ui.TimeWheelSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchScreen(
    viewModel: BatchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.process(uris)
    }

    val legacyPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.process(uris)
    }

    if (uiState.showTimeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = viewModel::closeSheets, sheetState = sheetState) {
            TimeWheelSheet(
                hour = uiState.baseDateTime.hour,
                minute = uiState.baseDateTime.minute,
                second = uiState.baseDateTime.second,
                onConfirm = viewModel::updateTime,
            )
        }
    }

    if (uiState.showDateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = viewModel::closeSheets, sheetState = sheetState) {
            DateWheelSheet(
                day = uiState.baseDateTime.dayOfMonth,
                month = uiState.baseDateTime.monthValue,
                year = uiState.baseDateTime.year,
                onConfirm = viewModel::updateDate,
            )
        }
    }

    TimeshtampScreenScaffold(title = "Импорт фото") { padding ->
        TimeshtampScrollColumn(padding = padding) {
            if (uiState.albums.isNotEmpty()) {
                TimeshtampSectionCard {
                    AlbumPicker(
                        albums = uiState.albums,
                        selectedAlbumId = uiState.selectedAlbumId,
                        enabled = !uiState.processing,
                        onSelect = viewModel::selectAlbum,
                    )
                }
            }

            TimeshtampSectionCard {
                DateTimeStampField(
                    stampText = uiState.stampText,
                    label = "Базовая дата и время",
                    onDateClick = viewModel::openDateSheet,
                    onTimeClick = viewModel::openTimeSheet,
                    enabled = !uiState.processing,
                )
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Выбор файлов",
                        subtitle = "Ошибка одного файла не останавливает очередь.",
                    )
                    Button(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !uiState.processing,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Выбрать фото") }
                    Button(
                        onClick = { legacyPicker.launch(arrayOf("image/*")) },
                        enabled = !uiState.processing,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Выбрать через файловый менеджер") }
                }
            }

            if (uiState.processing) {
                TimeshtampProgressBlock(
                    progress = uiState.progress,
                    label = "Обработка… ${(uiState.progress * 100).toInt()}%",
                )
            }

            uiState.result?.let { result ->
                TimeshtampSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                        if (result.aborted) {
                            Text(
                                text = result.abortReason ?: "Импорт отменён",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            Text(
                                text = "Готово: ${result.successCount} из ${result.items.size}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (result.failures.isNotEmpty()) {
                                Text(
                                    text = "Ошибки: ${result.failures.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                result.failures.take(5).forEach { failure ->
                                    Text(
                                        text = failure.error ?: "Ошибка",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumPicker(
    albums: List<com.timeshtamp.core.domain.Album>,
    selectedAlbumId: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = albums.firstOrNull { it.id == selectedAlbumId }?.name ?: "Альбом"

    Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
        TimeshtampSectionHeader(
            title = "Альбом",
            subtitle = "Фото будут сохранены в выбранный альбом",
        )
        Box {
            Button(
                onClick = { if (enabled) expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(selectedName)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                albums.forEach { album ->
                    DropdownMenuItem(
                        text = { Text(album.name) },
                        onClick = {
                            onSelect(album.id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

