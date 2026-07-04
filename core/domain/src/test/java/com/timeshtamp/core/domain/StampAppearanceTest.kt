package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StampAppearanceTest {
    @Test
    fun fontSizeStepLabels_allFiveSteps() {
        assertEquals("−2 pt", StampFontSizeSteps.label(-2))
        assertEquals("−1 pt", StampFontSizeSteps.label(-1))
        assertEquals("Обычный", StampFontSizeSteps.label(0))
        assertEquals("+1 pt", StampFontSizeSteps.label(1))
        assertEquals("+2 pt", StampFontSizeSteps.label(2))
    }

    @Test
    fun fontSizeStepLabels_clampOutOfRange() {
        assertEquals("−2 pt", StampFontSizeSteps.label(-99))
        assertEquals("+2 pt", StampFontSizeSteps.label(99))
    }

    @Test
    fun fontMetrics_renderScale_scalesWithStep() {
        val normal = StampFontMetrics.renderScale(StampPreset.INDUSTRIAL, step = 0)
        val larger = StampFontMetrics.renderScale(StampPreset.INDUSTRIAL, step = 2)
        assertEquals(1f, normal, 0.001f)
        assertTrue(larger > normal)
        assertTrue(larger <= 2f)
    }

    @Test
    fun fontMetrics_previewSp_neverBelowEight() {
        assertTrue(StampFontMetrics.settingsPreviewSp(StampPreset.DVR, -2) >= 8)
        assertTrue(StampFontMetrics.overlayPreviewSp(StampPreset.DVR, -2) >= 8)
    }

    @Test
    fun presetDefaults_industrialAndDvrDiffer() {
        val industrial = StampPresetDefaults.forPreset(StampPreset.INDUSTRIAL)
        val dvr = StampPresetDefaults.forPreset(StampPreset.DVR)
        assertEquals(StampFontFamily.SANS, industrial.fontFamily)
        assertEquals(StampFontFamily.MONO, dvr.fontFamily)
        assertTrue(industrial.outlineEnabled)
        assertFalse(dvr.outlineEnabled)
    }

    @Test
    fun presetDefaults_dvrHasNoOutline() {
        val appearance = StampPresetDefaults.forPreset(StampPreset.DVR)
        assertEquals(false, appearance.outlineEnabled)
        assertEquals(StampFontFamily.MONO, appearance.fontFamily)
    }

    @Test
    fun batchResult_counts() {
        val result = BatchResult(
            items = listOf(
                BatchItemResult("a", success = true),
                BatchItemResult("b", error = "x"),
                BatchItemResult("c", success = true),
            ),
        )
        assertEquals(2, result.successCount)
        assertEquals(1, result.failureCount)
        assertEquals(1, result.failures.size)
    }
}
