package com.timeshtamp.core.domain

import java.time.LocalDateTime
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeAdvanceExtendedTest {
    @Test
    fun advance_fixedRandom_addsExactSeconds() {
        val current = LocalDateTime.of(2026, 7, 3, 12, 0, 0)
        val next = TimeAdvance.advance(
            current = current,
            minSeconds = 300,
            maxSeconds = 300,
            randomizeSeconds = false,
            random = Random(0),
        )
        assertEquals(current.plusSeconds(300), next)
    }

    @Test
    fun advance_withRandomizeSeconds_keepsDateAndTimeParts() {
        val current = LocalDateTime.of(2026, 7, 3, 12, 0, 30)
        val next = TimeAdvance.advance(
            current = current,
            minSeconds = 120,
            maxSeconds = 120,
            randomizeSeconds = true,
            random = Random(1),
        )
        val expected = current.plusSeconds(120)
        assertEquals(expected.year, next.year)
        assertEquals(expected.month, next.month)
        assertEquals(expected.dayOfMonth, next.dayOfMonth)
        assertEquals(expected.hour, next.hour)
        assertEquals(expected.minute, next.minute)
        assertTrue(next.second in 0..59)
    }

    @Test
    fun randomizeSeconds_keepsDateParts() {
        val current = LocalDateTime.of(2026, 2, 28, 10, 15, 0)
        val next = TimeAdvance.randomizeSeconds(current, Random(3))
        assertEquals(2026, next.year)
        assertEquals(2, next.monthValue)
        assertEquals(28, next.dayOfMonth)
        assertEquals(10, next.hour)
        assertEquals(15, next.minute)
    }
}
