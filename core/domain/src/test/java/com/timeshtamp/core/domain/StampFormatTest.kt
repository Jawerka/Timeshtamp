package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.Random

class StampFormatTest {
    @Test
    fun pads_single_digits() {
        val dt = LocalDateTime.of(2026, 1, 2, 3, 4, 5)
        assertEquals("02.01.2026 03:04:05", StampFormat.format(dt))
    }

    @Test
    fun pattern_length_stable() {
        val dt = LocalDateTime.of(2026, 12, 31, 23, 59, 59)
        assertEquals(19, StampFormat.format(dt).length)
    }
}

class BatchValidatorMoreTest {
    @Test
    fun accepts_valid_batch() {
        val (ok, err) = BatchValidator.validate(5, 5)
        assertTrue(ok)
        assertEquals(null, err)
    }

    @Test
    fun randomizeSeconds_changesSecondOnly() {
        val base = LocalDateTime.of(2026, 7, 3, 10, 0, 0)
        val random = Random(1)
        val next = TimeAdvance.randomizeSeconds(base, random = random)
        assertEquals(base.year, next.year)
        assertEquals(base.hour, next.hour)
        assertTrue(next.second in 0..59)
    }
}
