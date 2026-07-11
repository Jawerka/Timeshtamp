package com.timeshtamp.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timeshtamp.core.domain.AppThemeMode
import com.timeshtamp.core.domain.LunchBreakSettings
import com.timeshtamp.core.domain.TimeOffsetLimits
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.core.ui.components.StampSettingsPreview
import com.timeshtamp.core.ui.components.TimeshtampScreenScaffold
import com.timeshtamp.core.ui.components.TimeshtampScrollColumn
import com.timeshtamp.core.ui.components.TimeshtampSectionCard
import com.timeshtamp.core.ui.components.TimeshtampSectionHeader
import com.timeshtamp.feature.settings.ui.StampPositionSection
import com.timeshtamp.feature.settings.ui.StampStyleSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val regenerateState by viewModel.regenerateState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val folderTreeGranted by viewModel.folderTreeGranted.collectAsStateWithLifecycle()
    var showRegenerateConfirm by rememberSaveable { mutableStateOf(false) }

    val folderAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> viewModel.onFolderAccessGranted(uri) }

    if (showRegenerateConfirm) {
        AlertDialog(
            onDismissRequest = { showRegenerateConfirm = false },
            title = { Text("Перегенерировать все штампы?") },
            text = {
                Text(
                    "Все фото в галерее будут перештампованы с текущими настройками стиля и расположения. " +
                        "Даты на фото не изменятся.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRegenerateConfirm = false
                        viewModel.startRegenerateAll()
                    },
                ) { Text("Запустить") }
            },
            dismissButton = {
                TextButton(onClick = { showRegenerateConfirm = false }) { Text("Отмена") }
            },
        )
    }

    if (regenerateState.running || regenerateState.finished) {
        RegenerateProgressDialog(
            state = regenerateState,
            onCancel = viewModel::cancelRegenerate,
            onDismiss = viewModel::dismissRegenerateResult,
        )
    }

    if (syncState.message != null && !syncState.running) {
        AlertDialog(
            onDismissRequest = viewModel::dismissSyncResult,
            title = { Text("Синхронизация галереи") },
            text = { Text(syncState.message.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissSyncResult) { Text("Закрыть") }
            },
        )
    }

    TimeshtampScreenScaffold(title = "Настройки") { padding ->
        TimeshtampScrollColumn(padding = padding) {
            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Оформление",
                        subtitle = "Тема интерфейса (камера и просмотр фото остаются тёмными)",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = AppThemeMode.entries.size,
                                ),
                            ) {
                                Text(
                                    when (mode) {
                                        AppThemeMode.SYSTEM -> "Система"
                                        AppThemeMode.LIGHT -> "Светлая"
                                        AppThemeMode.DARK -> "Тёмная"
                                    },
                                )
                            }
                        }
                    }
                }
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Штамп",
                        subtitle = "Стиль, цвет и расположение на фото",
                    )
                    StampSettingsPreview(appearance = settings.appearance)
                    StampStyleSection(
                        appearance = settings.appearance,
                        onAppearanceChange = { appearance ->
                            viewModel.update { it.copy(appearance = appearance) }
                        },
                        showSectionTitle = false,
                    )
                    HorizontalDivider()
                    StampPositionSection(
                        appearance = settings.appearance,
                        onAppearanceChange = { appearance ->
                            viewModel.update { it.copy(appearance = appearance) }
                        },
                    )
                    HorizontalDivider()
                    OutlinedButton(
                        onClick = { showRegenerateConfirm = true },
                        enabled = !regenerateState.running,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Перегенерировать все штампы")
                    }
                    Text(
                        "Применить текущий стиль ко всем уже сохранённым фото.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Сжатие stamped",
                        subtitle = "Целевые параметры для кнопки «Сжать» в галерее",
                    )
                    Text(
                        "Разрешение: ${StampCompressionSettings.formatMegapixels(settings.compression.targetMegapixels)}",
                    )
                    Slider(
                        value = settings.compression.targetMegapixels,
                        onValueChange = { value ->
                            viewModel.update {
                                it.copy(
                                    compression = it.compression.copy(
                                        targetMegapixels = StampCompressionSettings.snapMegapixels(value),
                                    ),
                                )
                            }
                        },
                        valueRange = StampCompressionSettings.MIN_MEGAPIXELS..
                            StampCompressionSettings.MAX_MEGAPIXELS,
                        steps = StampCompressionSettings.megapixelSliderSteps(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Размер: ${StampCompressionSettings.formatSizeKb(settings.compression.targetSizeKb)}",
                    )
                    Slider(
                        value = settings.compression.targetSizeKb.toFloat(),
                        onValueChange = { value ->
                            viewModel.update {
                                it.copy(
                                    compression = it.compression.copy(
                                        targetSizeKb = StampCompressionSettings.snapSizeKb(value),
                                    ),
                                )
                            }
                        },
                        valueRange = StampCompressionSettings.MIN_SIZE_KB.toFloat()..
                            StampCompressionSettings.MAX_SIZE_KB.toFloat(),
                        steps = StampCompressionSettings.sizeSliderSteps(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Применяется по кнопке «Сжать». Качество JPEG не ниже 95%. Оригинал не меняется.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Смещение времени после съёмки",
                        subtitle = "Случайный интервал между снимками: от ${TimeOffsetLimits.format(TimeOffsetLimits.MIN_SECONDS)} до ${TimeOffsetLimits.format(TimeOffsetLimits.MAX_SECONDS)}",
                    )
                    Text("Минимум: ${TimeOffsetLimits.format(settings.offsetMinSeconds)}")
                    Slider(
                        value = settings.offsetMinSeconds.toFloat(),
                        onValueChange = { v ->
                            val snapped = TimeOffsetLimits.snap(v)
                            viewModel.update {
                                it.copy(offsetMinSeconds = snapped.coerceAtMost(it.offsetMaxSeconds))
                            }
                        },
                        valueRange = TimeOffsetLimits.MIN_SECONDS.toFloat()..settings.offsetMaxSeconds.toFloat(),
                        steps = TimeOffsetLimits.sliderSteps(
                            TimeOffsetLimits.MIN_SECONDS,
                            settings.offsetMaxSeconds,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Максимум: ${TimeOffsetLimits.format(settings.offsetMaxSeconds)}")
                    Slider(
                        value = settings.offsetMaxSeconds.toFloat(),
                        onValueChange = { v ->
                            val snapped = TimeOffsetLimits.snap(v)
                            viewModel.update {
                                it.copy(offsetMaxSeconds = snapped.coerceAtLeast(it.offsetMinSeconds))
                            }
                        },
                        valueRange = settings.offsetMinSeconds.toFloat()..TimeOffsetLimits.MAX_SECONDS.toFloat(),
                        steps = TimeOffsetLimits.sliderSteps(
                            settings.offsetMinSeconds,
                            TimeOffsetLimits.MAX_SECONDS,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Обед",
                        subtitle = "Пропускать интервал обеда при случайном смещении времени",
                    )
                    ToggleRow(
                        title = "Учитывать обед",
                        checked = settings.lunchBreak.enabled,
                        onChecked = { checked ->
                            viewModel.update {
                                it.copy(lunchBreak = it.lunchBreak.copy(enabled = checked))
                            }
                        },
                    )
                    if (settings.lunchBreak.enabled) {
                        LunchTimeRow(
                            label = "Начало",
                            time = settings.lunchBreak.start,
                            onChange = { start ->
                                if (start.isBefore(settings.lunchBreak.end)) {
                                    viewModel.update {
                                        it.copy(lunchBreak = it.lunchBreak.copy(start = start))
                                    }
                                }
                            },
                        )
                        LunchTimeRow(
                            label = "Конец",
                            time = settings.lunchBreak.end,
                            onChange = { end ->
                                if (settings.lunchBreak.start.isBefore(end)) {
                                    viewModel.update {
                                        it.copy(lunchBreak = it.lunchBreak.copy(end = end))
                                    }
                                }
                            },
                        )
                    }
                }
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    ToggleRow(
                        title = "Случайные секунды",
                        checked = settings.randomizeSeconds,
                        onChecked = { checked -> viewModel.update { it.copy(randomizeSeconds = checked) } },
                    )
                    HorizontalDivider()
                    ToggleRow(
                        title = "Записывать время штампа в файл (EXIF)",
                        checked = settings.syncExifDateTime,
                        onChecked = { checked -> viewModel.update { it.copy(syncExifDateTime = checked) } },
                    )
                    HorizontalDivider()
                    Text(
                        "Originals (фото без штампа) всегда скрыты от системной галереи.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider()
                    ToggleRow(
                        title = "Скрыть всю папку Timeshtamp",
                        checked = settings.hideAllFromGallery,
                        onChecked = { checked -> viewModel.update { it.copy(hideAllFromGallery = checked) } },
                    )
                }
            }

            TimeshtampSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                    TimeshtampSectionHeader(
                        title = "Галерея и папка",
                        subtitle = "Синхронизация DCIM/Timeshtamp с базой приложения (.nomedia не мешает)",
                    )
                    OutlinedButton(
                        onClick = viewModel::syncGallery,
                        enabled = !syncState.running,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (syncState.running) "Синхронизация…" else "Синхронизировать галерею")
                    }
                    OutlinedButton(
                        onClick = { folderAccessLauncher.launch(null) },
                        enabled = !syncState.running,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (folderTreeGranted) "Переподключить доступ к папке" else "Доступ к папке Timeshtamp",
                        )
                    }
                    Text(
                        "Для файлов, скопированных вручную (adb, файловый менеджер), один раз выдайте доступ к DCIM/Timeshtamp. " +
                            "Синхронизация добавляет и обновляет записи, но не удаляет лишние.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                "Приложение работает полностью офлайн. Фото сохраняются в DCIM/Timeshtamp/.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RegenerateProgressDialog(
    state: RegenerateUiState,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.running) onDismiss() },
        title = {
            Text(if (state.running) "Перегенерация…" else "Перегенерация завершена")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
                if (state.running) {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Обработано ${state.current} из ${state.total}")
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

@Composable
private fun LunchTimeRow(
    label: String,
    time: java.time.LocalTime,
    onChange: (java.time.LocalTime) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label: ${"%02d".format(time.hour)}:${"%02d".format(time.minute)}")
        Text("Часы: ${time.hour}")
        Slider(
            value = time.hour.toFloat(),
            onValueChange = { h -> onChange(time.withHour(h.toInt())) },
            valueRange = 0f..23f,
            steps = 22,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Минуты: ${time.minute}")
        Slider(
            value = time.minute.toFloat(),
            onValueChange = { m -> onChange(time.withMinute(m.toInt())) },
            valueRange = 0f..59f,
            steps = 58,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
