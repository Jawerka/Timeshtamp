package com.timeshtamp.core.domain

data class TimeAdvanceContext(
    val minSeconds: Int = TimeOffsetLimits.DEFAULT_MIN_SECONDS,
    val maxSeconds: Int = TimeOffsetLimits.DEFAULT_MAX_SECONDS,
    val randomizeSeconds: Boolean = true,
    val lunchBreak: LunchBreakSettings = LunchBreakSettings(),
) {
    companion object {
        fun from(settings: StampSettings): TimeAdvanceContext = TimeAdvanceContext(
            minSeconds = settings.offsetMinSeconds,
            maxSeconds = settings.offsetMaxSeconds,
            randomizeSeconds = settings.randomizeSeconds,
            lunchBreak = settings.lunchBreak,
        )
    }
}
