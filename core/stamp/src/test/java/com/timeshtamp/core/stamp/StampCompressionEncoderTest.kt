package com.timeshtamp.core.stamp

import android.graphics.Bitmap
import com.timeshtamp.core.domain.StampCompressionSettings
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class StampCompressionEncoderTest {
    @Test
    fun compress_fitsWithinTargetSize() {
        val bitmap = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        try {
            val settings = StampCompressionSettings(targetMegapixels = 5f, targetSizeKb = 400)
            val result = StampCompressionEncoder.compress(bitmap, settings)

            assertTrue(result.outputBytes <= settings.targetSizeBytes)
            assertTrue(result.targetMet)
            assertTrue(result.outputMegapixels <= settings.targetMegapixels + 0.1f)
            assertTrue(result.iterations in 1..8)
            assertTrue(result.jpegBytes.isNotEmpty())
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun compress_usesMinimumJpegQuality() {
        val bitmap = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        try {
            val result = StampCompressionEncoder.compress(
                bitmap,
                CompressionTarget(
                    megapixels = 2f,
                    maxBytes = 500 * 1024,
                    minQuality = StampCompressionEncoder.MIN_JPEG_QUALITY,
                ),
            )
            assertTrue(result.outputBytes > 0)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun scaleToMegapixels_downscalesLargeBitmap() {
        val bitmap = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        try {
            val scaled = BitmapUtils.scaleToMegapixels(bitmap, 5f)
            assertTrue(scaled.width * scaled.height <= 5_100_000)
            if (scaled !== bitmap) scaled.recycle()
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun compress_impossibleTarget_returnsBestEffort() {
        val bitmap = noisyBitmap(2000, 2000)
        try {
            val settings = StampCompressionSettings(targetMegapixels = 10f, targetSizeKb = 100)
            val result = StampCompressionEncoder.compress(bitmap, settings)

            assertFalse(result.targetMet)
            assertTrue(result.outputBytes > settings.targetSizeBytes)
            assertTrue(result.jpegBytes.isNotEmpty())
        } finally {
            bitmap.recycle()
        }
    }

    private fun noisyBitmap(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        val random = Random(42)
        for (i in pixels.indices) {
            pixels[i] = random.nextInt()
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }
}
