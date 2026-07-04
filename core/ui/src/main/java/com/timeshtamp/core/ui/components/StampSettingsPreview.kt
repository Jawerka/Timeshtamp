package com.timeshtamp.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFormat
import com.timeshtamp.core.stamp.StampLayoutCalculator
import com.timeshtamp.core.ui.TimeshtampDimens
import java.time.LocalDateTime
import kotlin.math.roundToInt

private val PreviewSampleDateTime = LocalDateTime.of(2026, 7, 3, 21, 5, 9)

@Composable
fun StampSettingsPreview(
    appearance: StampAppearance,
    modifier: Modifier = Modifier,
    sampleText: String = StampFormat.format(PreviewSampleDateTime),
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(TimeshtampDimens.thumbnailRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3A4556),
                        Color(0xFF1E2630),
                        Color(0xFF121820),
                    ),
                ),
            ),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val layout = remember(sampleText, appearance, widthPx, heightPx) {
            if (widthPx <= 0f || heightPx <= 0f) {
                null
            } else {
                StampLayoutCalculator.layout(sampleText, widthPx, heightPx, appearance)
            }
        }

        if (layout != null) {
            StampOverlayText(
                text = sampleText,
                appearance = appearance,
                fontSizePx = layout.measured.textSizePx,
                modifier = Modifier.offset {
                    IntOffset(layout.xPx.roundToInt(), layout.yTopPx.roundToInt())
                },
            )
        }

        Text(
            text = "Пример на фото",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.offset(x = 10.dp, y = 8.dp),
        )
    }
}
