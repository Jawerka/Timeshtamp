package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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

    @Test
    fun stampedName_withAlbumPrefix() {
        assertEquals("Отпуск-01.jpg", SequenceFileName.stampedName(1, "jpg", "Отпуск"))
        assertEquals("Trip-100.png", SequenceFileName.stampedName(100, "png", "Trip"))
    }

    @Test
    fun stampedName_withoutPrefix_matchesLegacy() {
        assertEquals("01.jpg", SequenceFileName.stampedName(1, "jpg", null))
        assertEquals("02.jpg", SequenceFileName.stampedName(2, "jpg", ""))
    }

    @Test
    fun sanitizeAlbumPrefix_removesInvalidChars() {
        assertEquals("Отпуск", SequenceFileName.sanitizeAlbumPrefix(" Отпуск "))
        assertEquals("Trip2025", SequenceFileName.sanitizeAlbumPrefix("Trip/2025"))
    }

    @Test
    fun sanitizeAlbumPrefix_rejectsEmpty() {
        assertThrows(IllegalArgumentException::class.java) {
            SequenceFileName.sanitizeAlbumPrefix("  /:*?  ")
        }
    }
}
