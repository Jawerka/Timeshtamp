package com.timeshtamp.feature.gallery

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.timeshtamp.feature.gallery.ui.ZoomableImageMath
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomableImageMathTest {
    @Test
    fun clampOffset_returnsZeroWhenNotZoomed() {
        val raw = Offset(120f, 80f)
        assertEquals(Offset.Zero, ZoomableImageMath.clampOffset(raw, IntSize(800, 600), 1f))
    }

    @Test
    fun clampOffset_limitsPanToScaledBounds() {
        val layout = IntSize(400, 300)
        val scale = 2f
        val maxX = (layout.width * (scale - 1f)) / 2f
        val maxY = (layout.height * (scale - 1f)) / 2f

        assertEquals(Offset(maxX, maxY), ZoomableImageMath.clampOffset(Offset(999f, 999f), layout, scale))
        assertEquals(Offset(-maxX, -maxY), ZoomableImageMath.clampOffset(Offset(-999f, -999f), layout, scale))
    }
}
