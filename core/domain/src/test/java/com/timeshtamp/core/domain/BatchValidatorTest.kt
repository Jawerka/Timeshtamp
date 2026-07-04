package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchValidatorTest {
    @Test
    fun validate_emptyFiles_rejected() {
        val (ok, error) = BatchValidator.validate(fileCount = 0, numberedCount = 0)
        assertFalse(ok)
        assertEquals("Нет файлов для обработки", error)
    }

    @Test
    fun validate_tooManyNumbered_rejected() {
        val (ok, error) = BatchValidator.validate(fileCount = 100, numberedCount = 100)
        assertFalse(ok)
        assertTrue(error!!.contains("100"))
        assertTrue(error.contains("99"))
    }

    @Test
    fun validate_atLimit_accepted() {
        val (ok, error) = BatchValidator.validate(fileCount = 99, numberedCount = 99)
        assertTrue(ok)
        assertNull(error)
    }

    @Test
    fun validate_singleFile_accepted() {
        val (ok, error) = BatchValidator.validate(fileCount = 1, numberedCount = 1)
        assertTrue(ok)
        assertNull(error)
    }
}
