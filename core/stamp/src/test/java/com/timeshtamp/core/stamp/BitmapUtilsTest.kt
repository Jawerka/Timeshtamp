package com.timeshtamp.core.stamp

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
