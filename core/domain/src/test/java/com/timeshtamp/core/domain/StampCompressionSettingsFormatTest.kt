package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StampCompressionSettingsFormatTest {
    @Test
    fun formatOutputSize_kilobytes() {
        assertEquals("380 КБ", StampCompressionSettings.formatOutputSize(380 * 1024))
    }

    @Test
    fun formatOutputSize_exactMegabyte() {
        assertEquals("1 МБ", StampCompressionSettings.formatOutputSize(1024 * 1024))
    }

    @Test
    fun formatOutputSize_fractionalMegabyte() {
        assertEquals("1.5 МБ", StampCompressionSettings.formatOutputSize((1.5 * 1024 * 1024).toLong()))
        assertEquals("3.2 МБ", StampCompressionSettings.formatOutputSize((3.2 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatSizeKb_kilobytesAndMegabytes() {
        assertEquals("300 КБ", StampCompressionSettings.formatSizeKb(300))
        assertEquals("1 МБ", StampCompressionSettings.formatSizeKb(1050))
        assertEquals("1.5 МБ", StampCompressionSettings.formatSizeKb(1500))
    }

    @Test
    fun formatOutputSize_largeFile() {
        assertEquals("5 МБ", StampCompressionSettings.formatOutputSize(5L * 1024 * 1024))
    }
}
