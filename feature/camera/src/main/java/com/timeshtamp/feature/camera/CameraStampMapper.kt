package com.timeshtamp.feature.camera

import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFontMetrics
import com.timeshtamp.core.domain.StampPreset
import com.timeshtamp.core.stamp.StampLayoutCalculator

data class CameraStampViewPlacement(
    val yTopPx: Float,
    val fontSizePx: Float,
)

object CameraStampMapper {
    /** Viewfinder size ignores stamp [StampAppearance.fontSizeStep]; fixed +6 pt on base. */
    private const val VIEWFINDER_FONT_STEP_BOOST = 6

    private fun viewfinderFontScale(preset: StampPreset): Float {
        val base = StampFontMetrics.renderScale(preset, 0)
        val boosted = StampFontMetrics.renderScale(preset, VIEWFINDER_FONT_STEP_BOOST)
        return boosted / base
    }

    /**
     * Maps stamp onto the full viewfinder [Box].
     * Style follows [appearance] except font size (see [VIEWFINDER_FONT_STEP_BOOST]);
     * horizontal placement is centered; vertical inset from settings.
     */
    fun mapToView(
        text: String,
        appearance: StampAppearance,
        viewWidthPx: Float,
        viewHeightPx: Float,
    ): CameraStampViewPlacement? {
        if (viewWidthPx <= 0f || viewHeightPx <= 0f) return null

        val viewAppearance = appearance.copy(fontSizeStep = 0)
        val layout = StampLayoutCalculator.layout(text, viewWidthPx, viewHeightPx, viewAppearance)
        val fontScale = viewfinderFontScale(appearance.preset)
        val fontSizePx = layout.measured.textSizePx * fontScale
        val sizeRatio = fontSizePx / layout.measured.textSizePx.coerceAtLeast(1f)
        val textHeightPx = layout.measured.textHeightPx * sizeRatio

        return CameraStampViewPlacement(
            yTopPx = (layout.yTopPx + layout.measured.textHeightPx - textHeightPx).coerceAtLeast(0f),
            fontSizePx = fontSizePx,
        )
    }
}
