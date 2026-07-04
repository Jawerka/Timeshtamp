package com.timeshtamp.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFontFamily
import com.timeshtamp.core.domain.StampFontSizeSteps
import com.timeshtamp.core.domain.StampPreset
import com.timeshtamp.core.domain.StampPresetDefaults
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StampStyleSection(
    appearance: StampAppearance,
    onAppearanceChange: (StampAppearance) -> Unit,
    modifier: Modifier = Modifier,
    showSectionTitle: Boolean = true,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing)) {
        if (showSectionTitle) {
            Text("Стиль", style = MaterialTheme.typography.titleMedium)
        }

        Text("Пресет оборудования", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StampPreset.entries.forEach { preset ->
                FilterChip(
                    selected = appearance.preset == preset,
                    onClick = {
                        onAppearanceChange(
                            StampPresetDefaults.forPreset(preset)
                                .copy(fontSizeStep = appearance.fontSizeStep),
                        )
                    },
                    label = { Text(preset.title) },
                )
            }
        }
        Text(
            text = appearance.preset.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Шрифт", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StampFontFamily.entries.forEach { font ->
                FilterChip(
                    selected = appearance.fontFamily == font,
                    onClick = { onAppearanceChange(appearance.copy(fontFamily = font)) },
                    label = { Text(font.label) },
                )
            }
        }

        Text(
            text = "Размер шрифта: ${StampFontSizeSteps.label(appearance.fontSizeStep)}",
            style = MaterialTheme.typography.labelLarge,
        )
        Slider(
            value = appearance.fontSizeStep.toFloat(),
            onValueChange = { value ->
                onAppearanceChange(
                    appearance.copy(
                        fontSizeStep = value.roundToInt()
                            .coerceIn(StampFontSizeSteps.MIN, StampFontSizeSteps.MAX),
                    ),
                )
            },
            valueRange = StampFontSizeSteps.MIN.toFloat()..StampFontSizeSteps.MAX.toFloat(),
            steps = StampFontSizeSteps.MAX - StampFontSizeSteps.MIN - 1,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Цвет текста", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StampPresetDefaults.textColorPalette.forEach { colorArgb ->
                val color = Color(colorArgb)
                val selected = appearance.textColorArgb == colorArgb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(0.4f),
                            shape = CircleShape,
                        )
                        .clickable { onAppearanceChange(appearance.copy(textColorArgb = colorArgb)) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Обводка текста")
            Switch(
                checked = appearance.outlineEnabled,
                onCheckedChange = { enabled ->
                    onAppearanceChange(appearance.copy(outlineEnabled = enabled))
                },
            )
        }

        if (appearance.outlineEnabled) {
            Text("Цвет обводки", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val outlinePalette = listOf(
                    0xE6000000.toInt(),
                    0xCC000000.toInt(),
                    0xFFFFFFFF.toInt(),
                    0xFF1A1200.toInt(),
                    0xFF003300.toInt(),
                )
                outlinePalette.forEach { colorArgb ->
                    val color = Color(colorArgb)
                    val selected = appearance.outlineColorArgb == colorArgb
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(0.4f),
                                shape = CircleShape,
                            )
                            .clickable { onAppearanceChange(appearance.copy(outlineColorArgb = colorArgb)) },
                    )
                }
            }
        }
    }
}
