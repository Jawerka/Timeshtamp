package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeOffsetLimitsTest {
    @Test
    fun format_secondsOnly() {
        assertEquals("30 сек", TimeOffsetLimits.format(30))
    }

    @Test
    fun format_wholeMinutes() {
        assertEquals("7 мин", TimeOffsetLimits.format(420))
        assertEquals("20 мин", TimeOffsetLimits.format(1200))
    }

    @Test
    fun format_minutesAndSeconds() {
        assertEquals("1 мин 30 сек", TimeOffsetLimits.format(90))
    }

    @Test
    fun snap_roundsToStep() {
        assertEquals(30, TimeOffsetLimits.snap(44f))
        assertEquals(30, TimeOffsetLimits.snap(30f))
        assertEquals(1200, TimeOffsetLimits.snap(1199f))
    }

    @Test
    fun normalize_ordersValues() {
        assertEquals(30 to 60, TimeOffsetLimits.normalize(60, 30))
    }
}
