package com.timeshtamp.core.domain

import java.time.LocalTime

data class LunchBreakSettings(
    val enabled: Boolean = false,
    val start: LocalTime = LocalTime.of(12, 0),
    val end: LocalTime = LocalTime.of(13, 0),
) {
    init {
        if (enabled) {
            require(start.isBefore(end)) { "Lunch start must be before end" }
        }
    }
}
