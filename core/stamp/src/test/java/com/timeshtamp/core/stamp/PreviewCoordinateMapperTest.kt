package com.timeshtamp.core.stamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewCoordinateMapperTest {
    @Test
    fun fitCenter_matchingAspect_hasZeroOffset() {
        val mapping = PreviewCoordinateMapper.compute(
            viewWidth = 1080f,
            viewHeight = 2340f,
            imageWidth = 2160f,
            imageHeight = 4680f,
            scaleType = PreviewCoordinateMapper.ScaleType.FIT_CENTER,
        )
        assertEquals(0.5f, mapping.scale, 0.0001f)
        assertEquals(0f, mapping.offsetX, 0.0001f)
        assertEquals(0f, mapping.offsetY, 0.0001f)
    }

    @Test
    fun fitCenter_portraitView_landscapeSensor_letterboxesTopBottom() {
        val mapping = PreviewCoordinateMapper.compute(
            viewWidth = 1080f,
            viewHeight = 2340f,
            imageWidth = 3024f,
            imageHeight = 4032f,
            scaleType = PreviewCoordinateMapper.ScaleType.FIT_CENTER,
        )
        assertTrue(mapping.offsetX >= 0f)
        assertTrue(mapping.offsetY > 0f)
        assertTrue(mapping.scale < 1f)
    }

    @Test
    fun fillCenter_mismatchedAspect_cropsWithNegativeOffset() {
        val mapping = PreviewCoordinateMapper.compute(
            viewWidth = 1080f,
            viewHeight = 2340f,
            imageWidth = 4032f,
            imageHeight = 3024f,
            scaleType = PreviewCoordinateMapper.ScaleType.FILL_CENTER,
        )
        assertTrue(mapping.offsetX < 0f)
    }
}
