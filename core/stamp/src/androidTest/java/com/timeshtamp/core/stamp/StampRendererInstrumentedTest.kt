package com.timeshtamp.core.stamp

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timeshtamp.core.domain.StampFormat
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class StampRendererInstrumentedTest {
    @Test
    fun render_changesPixels() {
        val source = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.BLUE)
        val centerBefore = source.getPixel(300, 220)

        val stamped = StampRenderer.render(
            source,
            LocalDateTime.of(2026, 7, 3, 12, 34, 56),
            com.timeshtamp.core.domain.StampPresetDefaults.forPreset(
                com.timeshtamp.core.domain.StampPreset.INDUSTRIAL,
            ),
        )

        assertTrue(stamped.width == 320)
        val centerAfter = stamped.getPixel(300, 220)
        assertNotEquals(centerBefore, centerAfter)
        stamped.recycle()
        source.recycle()
    }

    @Test
    fun format_isStable() {
        val text = StampFormat.format(LocalDateTime.of(2026, 1, 2, 3, 4, 5))
        assertTrue(text.contains("2026"))
    }
}
