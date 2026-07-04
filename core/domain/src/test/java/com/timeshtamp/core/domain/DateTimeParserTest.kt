package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class DateTimeParserTest {
    @Test
    fun parse_valid() {
        val dt = DateTimeParser.parse("03.07.2026", "21:30:45")
        assertNotNull(dt)
        assertEquals(2026, dt!!.year)
        assertEquals(7, dt.monthValue)
        assertEquals(3, dt.dayOfMonth)
    }

    @Test
    fun parse_invalid() {
        assertNull(DateTimeParser.parse("bad", "21:30:45"))
    }

    @Test
    fun epoch_roundtrip() {
        val original = LocalDateTime.of(2026, 7, 3, 15, 0, 0)
        val ms = TimeAdvance.toEpochMillis(original)
        val restored = TimeAdvance.fromEpochMillis(ms)
        assertEquals(original, restored)
    }
}
