package com.timeshtamp.core.stamp

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class BitmapUtilsTest {
    @Test
    fun calculateInSampleSize_downsamplesLargeDimensions() {
        assertEquals(1, BitmapUtils.calculateInSampleSize(2048, 1536, 8192))
        assertEquals(1, BitmapUtils.calculateInSampleSize(5000, 3000, 8192))
        assertEquals(2, BitmapUtils.calculateInSampleSize(9000, 6000, 8192))
        assertEquals(2, BitmapUtils.calculateInSampleSize(5000, 3000, 4096))
    }

    @Test
    fun calculateInSampleSize_handlesInvalidBounds() {
        assertEquals(1, BitmapUtils.calculateInSampleSize(0, 100, 8192))
        assertEquals(1, BitmapUtils.calculateInSampleSize(-1, 100, 8192))
    }

    @Test
    fun maxDecodeDimension_is8192() {
        assertEquals(8192, BitmapUtils.MAX_DECODE_DIMENSION)
    }

    @Test
    fun applyStampDateTimeExif_roundTrip() {
        val bitmap = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888)
        val rawJpeg = BitmapUtils.compressJpeg(bitmap)
        val dateTime = LocalDateTime.of(2026, 3, 15, 14, 30, 45)
        val stamped = BitmapUtils.applyStampDateTimeExif(rawJpeg, dateTime)
        val readBack = BitmapUtils.readExifDateTimeString(stamped)
        assertEquals("2026:03:15 14:30:45", readBack)
        bitmap.recycle()
    }

    @Test
    fun readExifDateTimeMs_parsesOriginalTag() {
        val bitmap = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888)
        val rawJpeg = BitmapUtils.compressJpeg(bitmap)
        val dateTime = LocalDateTime.of(2025, 7, 1, 9, 0, 0)
        val stamped = BitmapUtils.applyStampDateTimeExif(rawJpeg, dateTime)
        val ms = BitmapUtils.readExifDateTimeMs(stamped)
        assertEquals(
            dateTime.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
            ms,
        )
        bitmap.recycle()
    }
}
