package com.timeshtamp.core.stamp

import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class StampLayoutCalculatorTest {
    private val text = StampFormat.format(LocalDateTime.of(2026, 7, 3, 14, 25, 36))
    private val appearance = StampAppearance()

    @Test
    fun layout_matchesRendererMeasurementPath() {
        val layout = StampLayoutCalculator.layout(text, 1080f, 1920f, appearance)
        assertTrue(layout.measured.textWidthPx > 0f)
        assertTrue(layout.measured.textHeightPx > 0f)
        assertTrue(layout.measured.textSizePx >= 10f)
        assertTrue(layout.xPx >= 0f)
        assertTrue(layout.yBaselinePx >= layout.measured.textHeightPx)
    }

    @Test
    fun layout_tinyCanvas_doesNotThrow() {
        val layout = StampLayoutCalculator.layout(text, 1f, 1f, appearance)
        assertEquals(0f, layout.xPx)
    }

    @Test
    fun layout_largerFontStep_increasesTextSize() {
        val normal = StampLayoutCalculator.measureText(text, 1080f, 1920f, appearance)
        val larger = StampLayoutCalculator.measureText(
            text,
            1080f,
            1920f,
            appearance.copy(fontSizeStep = 2),
        )
        assertTrue(larger.textSizePx > normal.textSizePx)
    }
}
