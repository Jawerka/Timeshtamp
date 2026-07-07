package com.timeshtamp.core.domain

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object DateTimeParser {
    private val formatter = DateTimeFormatter.ofPattern(StampFormat.PATTERN)

    fun parse(date: String, time: String): LocalDateTime? {
        return try {
            LocalDateTime.parse("${date.trim()} ${time.trim()}", formatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

object BatchValidator {
    const val MAX_NUMBERED_FILES = 999

    fun validate(fileCount: Int, numberedCount: Int): Pair<Boolean, String?> {
        if (fileCount == 0) {
            return false to "Нет файлов для обработки"
        }
        if (numberedCount > MAX_NUMBERED_FILES) {
            return false to "Слишком много файлов для нумерации: $numberedCount. Максимум $MAX_NUMBERED_FILES."
        }
        return true to null
    }
}
