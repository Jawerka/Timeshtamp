package com.timeshtamp.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeshtampMediaQueryTest {
    @Test
    fun buildRelativePath_joinsDirAndName() {
        assertEquals(
            "DCIM/Timeshtamp/stamped/01.jpg",
            TimeshtampMediaQuery.buildRelativePath("DCIM/Timeshtamp/stamped/", "01.jpg"),
        )
    }

    @Test
    fun buildRelativePath_avoidsDuplicateName() {
        assertEquals(
            "DCIM/Timeshtamp/stamped/01.jpg",
            TimeshtampMediaQuery.buildRelativePath("DCIM/Timeshtamp/stamped/01.jpg", "01.jpg"),
        )
    }

    @Test
    fun isTimeshtampImage_rejectsNomedia() {
        assertFalse(TimeshtampMediaQuery.isTimeshtampImage(".nomedia", "image/jpeg"))
    }

    @Test
    fun isTimeshtampImage_acceptsJpegByExtension() {
        assertTrue(TimeshtampMediaQuery.isTimeshtampImage("photo.jpg", null))
    }

    @Test
    fun isTimeshtampImage_acceptsImageMime() {
        assertTrue(TimeshtampMediaQuery.isTimeshtampImage("x", "image/png"))
    }
}
