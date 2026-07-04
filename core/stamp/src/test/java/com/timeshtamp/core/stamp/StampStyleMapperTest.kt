package com.timeshtamp.core.stamp

import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFontMetrics
import com.timeshtamp.core.domain.StampPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class StampStyleMapperTest {
    @Test
    fun fromAppearance_appliesFontSizeScale() {
        val base = StampStyleMapper.fromAppearance(
            StampAppearance(preset = StampPreset.INDUSTRIAL, fontSizeStep = 0),
        )
        val larger = StampStyleMapper.fromAppearance(
            StampAppearance(preset = StampPreset.INDUSTRIAL, fontSizeStep = 2),
        )
        val expectedScale = StampFontMetrics.renderScale(StampPreset.INDUSTRIAL, 2)
        assertEquals(base.heightPercent * expectedScale, larger.heightPercent, 0.0001f)
    }

    @Test
    fun fromAppearance_presetHeightPercent() {
        val classic = StampStyleMapper.fromAppearance(StampAppearance(preset = StampPreset.PHOTO_CLASSIC))
        val dvr = StampStyleMapper.fromAppearance(StampAppearance(preset = StampPreset.DVR))
        assertTrue(classic.heightPercent > dvr.heightPercent)
    }

    @Test
    fun fromAppearance_copiesOutlineFlags() {
        val appearance = StampAppearance(
            preset = StampPreset.DVR,
            outlineEnabled = false,
            textColorArgb = 0xFF112233.toInt(),
            outlineColorArgb = 0xFF445566.toInt(),
        )
        val style = StampStyleMapper.fromAppearance(appearance)
        assertEquals(false, style.outlineEnabled)
        assertEquals(appearance.textColorArgb, style.textColor)
        assertEquals(appearance.outlineColorArgb, style.outlineColor)
    }
}
