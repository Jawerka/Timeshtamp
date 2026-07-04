package com.timeshtamp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.timeshtamp.core.ui.TimeshtampColors
import com.timeshtamp.core.ui.TimeshtampDimens

enum class DateTimeFieldStyle {
    /** Card with label — settings, import */
    Standard,
    /** Compact row on dark camera preview */
    CameraOverlay,
}

@Composable
fun DateTimeStampField(
    stampText: String,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Дата и время",
    enabled: Boolean = true,
    style: DateTimeFieldStyle = DateTimeFieldStyle.Standard,
) {
    val overlayColors = ButtonDefaults.outlinedButtonColors(contentColor = TimeshtampColors.onMediaSurface)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing),
    ) {
        if (style == DateTimeFieldStyle.Standard) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = stampText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TimeshtampDimens.chipSpacing),
        ) {
            OutlinedButton(
                onClick = onDateClick,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                colors = if (style == DateTimeFieldStyle.CameraOverlay) overlayColors else ButtonDefaults.outlinedButtonColors(),
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = "Дата")
                Text("Дата", modifier = Modifier.padding(start = TimeshtampDimens.iconTextGap))
            }
            OutlinedButton(
                onClick = onTimeClick,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                colors = if (style == DateTimeFieldStyle.CameraOverlay) overlayColors else ButtonDefaults.outlinedButtonColors(),
            ) {
                Icon(Icons.Default.Schedule, contentDescription = "Время")
                Text("Время", modifier = Modifier.padding(start = TimeshtampDimens.iconTextGap))
            }
        }
    }
}
