package com.timeshtamp.core.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Random

object TimeAdvance {
    fun randomizeSeconds(
        dateTime: LocalDateTime,
        lunchBreak: LunchBreakSettings = LunchBreakSettings(),
        random: Random = Random(),
    ): LocalDateTime {
        val randomized = dateTime.withSecond(random.nextInt(60))
        return applyLunchSkip(randomized, lunchBreak)
    }

    fun advance(
        current: LocalDateTime,
        minSeconds: Int,
        maxSeconds: Int,
        randomizeSeconds: Boolean,
        lunchBreak: LunchBreakSettings = LunchBreakSettings(),
        random: Random = Random(),
    ): LocalDateTime {
        val (min, max) = TimeOffsetLimits.normalize(minSeconds, maxSeconds)
        val addSeconds = min + random.nextInt((max - min).coerceAtLeast(0) + 1)
        var next = current.plusSeconds(addSeconds.toLong())
        if (randomizeSeconds) {
            next = next.withSecond(random.nextInt(60))
        }
        return applyLunchSkip(next, lunchBreak)
    }

    fun advance(
        current: LocalDateTime,
        context: TimeAdvanceContext,
        random: Random = Random(),
    ): LocalDateTime = advance(
        current = current,
        minSeconds = context.minSeconds,
        maxSeconds = context.maxSeconds,
        randomizeSeconds = context.randomizeSeconds,
        lunchBreak = context.lunchBreak,
        random = random,
    )

    fun applyLunchSkip(dateTime: LocalDateTime, lunchBreak: LunchBreakSettings): LocalDateTime {
        if (!lunchBreak.enabled) return dateTime
        val time = dateTime.toLocalTime()
        if (isWithinLunch(time, lunchBreak.start, lunchBreak.end)) {
            return dateTime.plus(Duration.between(lunchBreak.start, lunchBreak.end))
        }
        return dateTime
    }

    internal fun isWithinLunch(time: LocalTime, start: LocalTime, end: LocalTime): Boolean {
        return !time.isBefore(start) && time.isBefore(end)
    }

    fun toEpochMillis(dateTime: LocalDateTime, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return dateTime.atZone(zoneId).toInstant().toEpochMilli()
    }

    fun fromEpochMillis(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zoneId)
    }
}

object StampFormat {
    const val PATTERN = "dd.MM.yyyy HH:mm:ss"

    fun format(dateTime: LocalDateTime): String {
        val day = dateTime.dayOfMonth.toString().padStart(2, '0')
        val month = dateTime.monthValue.toString().padStart(2, '0')
        val year = dateTime.year
        val hour = dateTime.hour.toString().padStart(2, '0')
        val minute = dateTime.minute.toString().padStart(2, '0')
        val second = dateTime.second.toString().padStart(2, '0')
        return "$day.$month.$year $hour:$minute:$second"
    }
}
