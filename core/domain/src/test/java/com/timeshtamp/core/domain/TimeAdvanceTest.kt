package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.Random

class TimeAdvanceTest {
    @Test
    fun advance_movesForwardWithinBounds() {
        val base = LocalDateTime.of(2026, 7, 3, 10, 0, 0)
        val random = Random(42)
        val next = TimeAdvance.advance(base, 120, 420, randomizeSeconds = false, random = random)
        assertTrue(next.isAfter(base))
        val seconds = java.time.Duration.between(base, next).seconds
        assertTrue(seconds in 120..420)
    }

    @Test
    fun format_matchesPattern() {
        val dt = LocalDateTime.of(2026, 7, 3, 21, 5, 9)
        assertEquals("03.07.2026 21:05:09", StampFormat.format(dt))
    }

    @Test
    fun batchValidator_rejectsEmpty() {
        val (ok, msg) = BatchValidator.validate(0, 0)
        assertEquals(false, ok)
        assertTrue(msg!!.contains("Нет файлов"))
    }

    @Test
    fun batchValidator_rejectsTooManyNumbered() {
        val (ok, _) = BatchValidator.validate(100, 100)
        assertEquals(false, ok)
    }
}
