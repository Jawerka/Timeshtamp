package com.timeshtamp.core.domain

/**
 * Layout (insets from right/bottom) always comes from global settings so stamps stay aligned across photos.
 */
object StampAppearanceMerger {
    fun applyGlobalLayout(style: StampAppearance, global: StampAppearance): StampAppearance =
        style.copy(
            insetRightPercent = global.insetRightPercent,
            insetBottomPercent = global.insetBottomPercent,
        )

    fun forRender(photoAppearance: StampAppearance?, global: StampAppearance): StampAppearance {
        val style = photoAppearance ?: global
        return applyGlobalLayout(style, global)
    }
}
