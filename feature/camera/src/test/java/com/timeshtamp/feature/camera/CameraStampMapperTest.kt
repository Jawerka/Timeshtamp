package com.timeshtamp.feature.camera

import com.timeshtamp.core.domain.StampPreset
import com.timeshtamp.core.domain.StampPresetDefaults
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class CameraStampMapperTest {
    private val appearance = StampPresetDefaults.forPreset(StampPreset.INDUSTRIAL)

    @Test
    fun mapToView_returnsPlacementForValidViewfinder() {
        val placement = CameraStampMapper.mapToView(
            text = "01.01.2026 12:00:00",
            appearance = appearance,
            viewWidthPx = 1080f,
            viewHeightPx = 1920f,
        )
        assertNotNull(placement)
    }

    @Test
    fun mapToView_fontBoostIndependentOfFontSizeStep() {
        val smallStep = appearance.copy(fontSizeStep = 0)
        val largeStep = appearance.copy(fontSizeStep = 10)
        val base = CameraStampMapper.mapToView("01.01.2026 12:00:00", smallStep, 800f, 1200f)!!
        val boosted = CameraStampMapper.mapToView("01.01.2026 12:00:00", largeStep, 800f, 1200f)!!
        assertTrue(base.fontSizePx > 0f)
        assertTrue(kotlin.math.abs(base.fontSizePx - boosted.fontSizePx) <= 0.01f)
    }

    @Test
    fun mapToView_invalidSize_returnsNull() {
        assertNull(CameraStampMapper.mapToView("x", appearance, 0f, 100f))
    }
}
