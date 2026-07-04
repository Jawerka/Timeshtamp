package com.timeshtamp.core.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Random

object TimeAdvance {
    fun randomizeSeconds(dateTime: LocalDateTime, random: Random = Random()): LocalDateTime {
        return dateTime.withSecond(random.nextInt(60))
    }

    fun advance(
        current: LocalDateTime,
        minSeconds: Int,
        maxSeconds: Int,
        randomizeSeconds: Boolean,
        random: Random = Random(),
    ): LocalDateTime {
        val (min, max) = TimeOffsetLimits.normalize(minSeconds, maxSeconds)
        val addSeconds = min + random.nextInt((max - min).coerceAtLeast(0) + 1)
        var next = current.plusSeconds(addSeconds.toLong())
        if (randomizeSeconds) {
            next = randomizeSeconds(next, random)
        }
        return next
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
