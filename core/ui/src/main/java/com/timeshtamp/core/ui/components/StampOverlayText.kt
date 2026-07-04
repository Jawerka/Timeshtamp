package com.timeshtamp.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFontFamily
import com.timeshtamp.core.domain.StampPreset
import kotlin.math.roundToInt

private val outlineOffsets = listOf(
    -2 to 0, 2 to 0, 0 to -2, 0 to 2,
    -1 to -1, -1 to 1, 1 to -1, 1 to 1,
)

@Composable
fun StampOverlayText(
    text: String,
    appearance: StampAppearance,
    fontSizePx: Float,
    modifier: Modifier = Modifier,
    outlineScale: Float = 1f,
    outlineStepPx: Float? = null,
    outlineColorOverride: Color? = null,
    forceOutline: Boolean = false,
    contentAlpha: Float = 1f,
    textAlign: TextAlign = TextAlign.Start,
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { fontSizePx.toSp() }
    val style = TextStyle(
        fontFamily = appearance.fontFamily.toComposeFontFamily(),
        fontWeight = if (appearance.preset == StampPreset.MINIMAL) FontWeight.Normal else FontWeight.Bold,
        fontSize = fontSizeSp,
        textAlign = textAlign,
    )
    val effectiveOutlineStepPx = outlineStepPx ?: (2f * outlineScale).coerceAtLeast(1f)
    val showOutline = forceOutline || appearance.outlineEnabled
    val textWidthModifier = if (textAlign != TextAlign.Start) Modifier.fillMaxWidth() else Modifier
    val textColor = Color(appearance.textColorArgb).copy(alpha = Color(appearance.textColorArgb).alpha * contentAlpha)
    val baseOutlineColor = outlineColorOverride ?: Color(appearance.outlineColorArgb)
    val outlineColor = baseOutlineColor.copy(alpha = baseOutlineColor.alpha * contentAlpha)

    Box(modifier = modifier) {
        if (showOutline) {
            for ((ox, oy) in outlineOffsets) {
                Text(
                    text = text,
                    style = style,
                    color = outlineColor,
                    modifier = textWidthModifier.offset {
                        IntOffset(
                            (ox * effectiveOutlineStepPx).roundToInt(),
                            (oy * effectiveOutlineStepPx).roundToInt(),
                        )
                    },
                )
            }
        }
        Text(
            text = text,
            style = style,
            color = textColor,
            modifier = textWidthModifier,
        )
    }
}

private fun StampFontFamily.toComposeFontFamily(): FontFamily = when (this) {
    StampFontFamily.SANS -> FontFamily.SansSerif
    StampFontFamily.SERIF -> FontFamily.Serif
    StampFontFamily.MONO -> FontFamily.Monospace
    StampFontFamily.CONDENSED -> FontFamily.SansSerif
}
