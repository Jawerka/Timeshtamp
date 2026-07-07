package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime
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
    fun applyLunchSkip_movesTimeInsideLunchToAfterLunch() {
        val lunch = LunchBreakSettings(
            enabled = true,
            start = LocalTime.of(12, 0),
            end = LocalTime.of(13, 0),
        )
        val inside = LocalDateTime.of(2026, 7, 3, 12, 1, 30)
        val result = TimeAdvance.applyLunchSkip(inside, lunch)
        assertEquals(LocalDateTime.of(2026, 7, 3, 13, 1, 30), result)
    }

    @Test
    fun applyLunchSkip_leavesTimeOutsideLunchUnchanged() {
        val lunch = LunchBreakSettings(
            enabled = true,
            start = LocalTime.of(12, 0),
            end = LocalTime.of(13, 0),
        )
        val outside = LocalDateTime.of(2026, 7, 3, 13, 0, 0)
        assertEquals(outside, TimeAdvance.applyLunchSkip(outside, lunch))
    }

    @Test
    fun applyLunchSkip_disabled_isNoOp() {
        val lunch = LunchBreakSettings(enabled = false)
        val inside = LocalDateTime.of(2026, 7, 3, 12, 30, 0)
        assertEquals(inside, TimeAdvance.applyLunchSkip(inside, lunch))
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
        val (ok, _) = BatchValidator.validate(1000, 1000)
        assertEquals(false, ok)
    }
}
