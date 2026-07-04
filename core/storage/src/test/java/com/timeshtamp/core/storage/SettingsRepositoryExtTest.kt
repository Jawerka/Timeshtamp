package com.timeshtamp.core.storage.prefs

import androidx.datastore.preferences.core.preferencesOf
import com.timeshtamp.core.domain.StampFontFamily
import com.timeshtamp.core.domain.StampPreset
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.TimeOffsetLimits
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRepositoryExtTest {
    @Test
    fun readStampSettings_defaultsWhenEmpty() {
        val settings = readStampSettings(preferencesOf())
        assertEquals(TimeOffsetLimits.DEFAULT_MIN_SECONDS, settings.offsetMinSeconds)
        assertEquals(TimeOffsetLimits.DEFAULT_MAX_SECONDS, settings.offsetMaxSeconds)
        assertTrue(settings.randomizeSeconds)
        assertTrue(settings.hideOriginalsFromGallery)
        assertFalse(settings.hideAllFromGallery)
        assertEquals(StampPreset.INDUSTRIAL, settings.appearance.preset)
    }

    @Test
    fun readAppearance_invalidPresetFallsBackToIndustrial() {
        val prefs = preferencesOf(SettingsRepositoryKeys.stampPreset to "NOT_A_PRESET")
        val appearance = readAppearance(prefs)
        assertEquals(StampPreset.INDUSTRIAL, appearance.preset)
    }

    @Test
    fun readAppearance_fontSizeStepCoerced() {
        val prefs = preferencesOf(
            SettingsRepositoryKeys.stampPreset to StampPreset.DVR.name,
            SettingsRepositoryKeys.stampFontSizeStep to 99,
        )
        assertEquals(2, readAppearance(prefs).fontSizeStep)
    }

    @Test
    fun writeAppearance_roundTrip() {
        val mutable = androidx.datastore.preferences.core.mutablePreferencesOf()
        val appearance = readAppearance(preferencesOf(SettingsRepositoryKeys.stampPreset to StampPreset.MINIMAL.name))
            .copy(fontFamily = StampFontFamily.SERIF, fontSizeStep = -1)
        writeAppearance(mutable, appearance)
        val restored = readAppearance(mutable)
        assertEquals(StampPreset.MINIMAL, restored.preset)
        assertEquals(StampFontFamily.SERIF, restored.fontFamily)
        assertEquals(-1, restored.fontSizeStep)
    }

    @Test
    fun readStampSettings_migratesLegacyMinutes() {
        val settings = readStampSettings(
            preferencesOf(
                SettingsRepositoryKeys.offsetMin to 2,
                SettingsRepositoryKeys.offsetMax to 7,
            ),
        )
        assertEquals(120, settings.offsetMinSeconds)
        assertEquals(420, settings.offsetMaxSeconds)
    }

    @Test
    fun readLastStampDateTime_roundTrip() {
        val dateTime = LocalDateTime.of(2026, 3, 20, 18, 5, 33)
        val epochMs = TimeAdvance.toEpochMillis(dateTime)
        val restored = readLastStampDateTime(
            preferencesOf(SettingsRepositoryKeys.lastStampDateTimeMs to epochMs),
        )
        assertEquals(dateTime, restored)
    }

    @Test
    fun readLastStampDateTime_nullWhenMissing() {
        assertEquals(null, readLastStampDateTime(preferencesOf()))
    }
}
