package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SequenceFileNameTest {
    @Test
    fun formatIndex_padsBelow100() {
        assertEquals("01", SequenceFileName.formatIndex(1))
        assertEquals("99", SequenceFileName.formatIndex(99))
    }

    @Test
    fun formatIndex_noPadFrom100() {
        assertEquals("100", SequenceFileName.formatIndex(100))
        assertEquals("101", SequenceFileName.formatIndex(101))
    }

    @Test
    fun stampedName_usesExtension() {
        assertEquals("01.jpg", SequenceFileName.stampedName(1, "jpg"))
        assertEquals("100.png", SequenceFileName.stampedName(100, "png"))
    }
}
