package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StampAppearanceMergerTest {
    private val global = StampAppearance(
        insetRightPercent = 0.06f,
        insetBottomPercent = 0.05f,
        textColorArgb = 0xFFFFFFFF.toInt(),
    )
    private val photoStyle = StampAppearance(
        preset = StampPreset.DVR,
        textColorArgb = 0xFF33FF88.toInt(),
        insetRightPercent = 0.1f,
        insetBottomPercent = 0.12f,
    )

    @Test
    fun forRender_usesGlobalLayoutWithPhotoStyle() {
        val merged = StampAppearanceMerger.forRender(photoStyle, global)
        assertEquals(StampPreset.DVR, merged.preset)
        assertEquals(0xFF33FF88.toInt(), merged.textColorArgb)
        assertEquals(0.06f, merged.insetRightPercent, 0.0001f)
        assertEquals(0.05f, merged.insetBottomPercent, 0.0001f)
    }
}
