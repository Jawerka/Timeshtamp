package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StampAppearanceCodecTest {
    @Test
    fun encodeDecode_roundTrip() {
        val appearance = StampAppearance(
            preset = StampPreset.DVR,
            fontFamily = StampFontFamily.MONO,
            textColorArgb = 0xFF33FF88.toInt(),
            outlineEnabled = false,
            insetRightPercent = 0.08f,
            insetBottomPercent = 0.06f,
            fontSizeStep = 1,
        )

        val decoded = StampAppearanceCodec.decode(StampAppearanceCodec.encode(appearance))

        assertNotNull(decoded)
        assertEquals(appearance, decoded)
    }

    @Test
    fun decode_legacyAnchorFormat_migratesInsets() {
        val legacy = listOf(
            StampPreset.DVR.name,
            StampFontFamily.MONO.name,
            "8724152",
            "false",
            "-872415232",
            "1",
            "BOTTOM_RIGHT",
            "0.08",
            "0.03",
            "0.04",
        ).joinToString("|")

        val decoded = StampAppearanceCodec.decode(legacy)

        assertNotNull(decoded)
        assertEquals(0.05f, decoded!!.insetRightPercent, 0.0001f)
        assertEquals(0.04f, decoded.insetBottomPercent, 0.0001f)
    }

    @Test
    fun decode_nullOrInvalid_returnsNull() {
        assertNull(StampAppearanceCodec.decode(null))
        assertNull(StampAppearanceCodec.decode("broken"))
    }
}
