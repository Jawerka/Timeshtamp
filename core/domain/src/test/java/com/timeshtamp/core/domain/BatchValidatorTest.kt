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
        val (ok, error) = BatchValidator.validate(fileCount = 1000, numberedCount = 1000)
        assertFalse(ok)
        assertTrue(error!!.contains("1000"))
        assertTrue(error.contains("999"))
    }

    @Test
    fun validate_atLimit_accepted() {
        val (ok, error) = BatchValidator.validate(fileCount = 999, numberedCount = 999)
        assertTrue(ok)
        assertNull(error)
    }

    @Test
    fun validate_100Files_accepted() {
        val (ok, error) = BatchValidator.validate(fileCount = 100, numberedCount = 100)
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
