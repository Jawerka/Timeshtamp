package com.timeshtamp.core.domain

object StampAppearanceCodec {
    private const val SEP = '|'
    private const val FIELD_COUNT_V8 = 8
    private const val FIELD_COUNT = 10

    fun encode(appearance: StampAppearance): String = listOf(
        appearance.preset.name,
        appearance.fontFamily.name,
        appearance.textColorArgb.toString(),
        appearance.outlineEnabled.toString(),
        appearance.outlineColorArgb.toString(),
        appearance.fontSizeStep.toString(),
        appearance.insetRightPercent.toString(),
        appearance.insetBottomPercent.toString(),
        "0",
        "0",
    ).joinToString(SEP.toString())

    fun decode(raw: String?): StampAppearance? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(SEP)
        if (parts.size < FIELD_COUNT_V8) return null
        return runCatching {
            val (insetRight, insetBottom) = if (StampLayoutMigration.isLegacyAnchorField(parts[6])) {
                StampLayoutMigration.fromLegacy(
                    anchor = parts[6],
                    marginPercent = parts[7].toFloat(),
                    offsetXPercent = parts.getOrNull(8)?.toFloat() ?: 0f,
                    offsetYPercent = parts.getOrNull(9)?.toFloat() ?: 0f,
                )
            } else {
                parts[6].toFloat().coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX) to
                    parts[7].toFloat().coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
            }
            StampAppearance(
                preset = StampPreset.valueOf(parts[0]),
                fontFamily = StampFontFamily.valueOf(parts[1]),
                textColorArgb = parts[2].toInt(),
                outlineEnabled = parts[3].toBoolean(),
                outlineColorArgb = parts[4].toInt(),
                fontSizeStep = parts[5].toInt().coerceIn(StampFontSizeSteps.MIN, StampFontSizeSteps.MAX),
                insetRightPercent = insetRight,
                insetBottomPercent = insetBottom,
            )
        }.getOrNull()
    }
}
