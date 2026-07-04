package com.timeshtamp.core.stamp

import android.graphics.Typeface
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampLayoutLimits
import com.timeshtamp.core.domain.StampFontFamily
import com.timeshtamp.core.domain.StampFontMetrics
import com.timeshtamp.core.domain.StampPreset

data class StampStyle(
    val textColor: Int,
    val outlineColor: Int,
    val outlineEnabled: Boolean = true,
    val typeface: Typeface,
    val heightPercent: Float = 0.025f,
    val insetRightPercent: Float = 0.04f,
    val insetBottomPercent: Float = 0.04f,
    val minFontSizePx: Float = 10f,
)

object StampStyleMapper {
    fun fromAppearance(appearance: StampAppearance): StampStyle {
        val heightPercent = when (appearance.preset) {
            StampPreset.DVR, StampPreset.LCD_PANEL -> 0.022f
            StampPreset.PHOTO_CLASSIC -> 0.028f
            StampPreset.DASHCAM -> 0.024f
            else -> 0.025f
        }
        return StampStyle(
            textColor = appearance.textColorArgb,
            outlineColor = appearance.outlineColorArgb,
            outlineEnabled = appearance.outlineEnabled,
            typeface = typefaceFor(appearance.fontFamily, appearance.preset),
            heightPercent = heightPercent * StampFontMetrics.renderScale(
                appearance.preset,
                appearance.fontSizeStep,
            ),
            insetRightPercent = appearance.insetRightPercent.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX),
            insetBottomPercent = appearance.insetBottomPercent.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX),
        )
    }

    fun typefaceFor(family: StampFontFamily, preset: StampPreset): Typeface {
        val style = if (preset == StampPreset.MINIMAL) Typeface.NORMAL else Typeface.BOLD
        return when (family) {
            StampFontFamily.SANS -> Typeface.create(Typeface.SANS_SERIF, style)
            StampFontFamily.SERIF -> Typeface.create(Typeface.SERIF, style)
            StampFontFamily.MONO -> Typeface.create(Typeface.MONOSPACE, style)
            StampFontFamily.CONDENSED -> Typeface.create("sans-serif-condensed", style)
        }
    }
}
