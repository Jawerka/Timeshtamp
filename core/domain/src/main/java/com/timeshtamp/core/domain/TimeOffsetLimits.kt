package com.timeshtamp.core.domain

import kotlin.math.roundToInt

object TimeOffsetLimits {
    const val MIN_SECONDS = 30
    const val MAX_SECONDS = 20 * 60
    const val STEP_SECONDS = 30
    const val DEFAULT_MIN_SECONDS = 30
    const val DEFAULT_MAX_SECONDS = 7 * 60

    fun snap(rawSeconds: Float): Int {
        val stepped = ((rawSeconds - MIN_SECONDS) / STEP_SECONDS).roundToInt() * STEP_SECONDS + MIN_SECONDS
        return stepped.coerceIn(MIN_SECONDS, MAX_SECONDS)
    }

    fun sliderSteps(rangeStart: Int, rangeEnd: Int): Int {
        if (rangeEnd <= rangeStart) return 0
        return ((rangeEnd - rangeStart) / STEP_SECONDS - 1).coerceAtLeast(0)
    }

    fun normalize(minSeconds: Int, maxSeconds: Int): Pair<Int, Int> {
        val min = minSeconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        val max = maxSeconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        return if (min <= max) min to max else max to min
    }

    fun format(seconds: Int): String {
        return when {
            seconds < 60 -> "$seconds сек"
            seconds % 60 == 0 -> "${seconds / 60} мин"
            else -> "${seconds / 60} мин ${seconds % 60} сек"
        }
    }
}
