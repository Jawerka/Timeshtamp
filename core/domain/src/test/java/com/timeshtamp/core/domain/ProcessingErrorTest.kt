package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ProcessingErrorTest {

    @Test
    fun userMessage_allVariants() {
        assertEquals("Нет источника изображения", ProcessingError.NoSource.userMessage())
        assertEquals("Фото не найдено", ProcessingError.NotFound.userMessage())
        assertEquals("Не удалось прочитать изображение", ProcessingError.DecodeFailed.userMessage())
        assertEquals("Ошибка сохранения файла", ProcessingError.StorageFailed.userMessage())
        assertEquals("disk full", ProcessingError.Unknown(IllegalStateException("disk full")).userMessage())
        assertEquals("Неизвестная ошибка", ProcessingError.Unknown(null).userMessage())
    }

    @Test
    fun toProcessingError_mapsProcessingException() {
        val ex = ProcessingException(ProcessingError.DecodeFailed)
        assertEquals(ProcessingError.DecodeFailed, ex.toProcessingError())
    }

    @Test
    fun toProcessingError_mapsDecodeIllegalArgument() {
        val ex = IllegalArgumentException("Unable to decode image")
        assertEquals(ProcessingError.DecodeFailed, ex.toProcessingError())
    }
}
