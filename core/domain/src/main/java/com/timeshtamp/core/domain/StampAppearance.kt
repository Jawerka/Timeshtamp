package com.timeshtamp.core.domain

enum class StampPreset(val title: String, val subtitle: String) {
    INDUSTRIAL("Стройка", "Жёлтый жирный — стройкамера"),
    DVR("Видеорегистратор", "Зелёный моноширинный — CCTV"),
    DASHCAM("Авторегистратор", "Белый с чёрной обводкой"),
    PHOTO_CLASSIC("Фотоаппарат", "Красные цифры — классика"),
    MINIMAL("Минимализм", "Белый, тонкий контур"),
    LCD_PANEL("LCD-панель", "Янтарный дисплей прибора"),
}

enum class StampFontFamily(val label: String) {
    SANS("Sans (Roboto)"),
    SERIF("Serif (Noto)"),
    MONO("Mono (Roboto Mono)"),
    CONDENSED("Condensed"),
}

data class StampAppearance(
    val preset: StampPreset = StampPreset.INDUSTRIAL,
    val fontFamily: StampFontFamily = StampFontFamily.SANS,
    val textColorArgb: Int = 0xFFFFD23C.toInt(),
    val outlineEnabled: Boolean = true,
    val outlineColorArgb: Int = 0xCC000000.toInt(),
    val fontSizeStep: Int = 0,
    val insetRightPercent: Float = 0.04f,
    val insetBottomPercent: Float = 0.04f,
)

object StampFontSizeSteps {
    const val MIN = -2
    const val MAX = 2
    val options: List<Int> = listOf(-2, -1, 0, 1, 2)

    fun label(step: Int): String = when (step.coerceIn(MIN, MAX)) {
        -2 -> "−2 pt"
        -1 -> "−1 pt"
        0 -> "Обычный"
        1 -> "+1 pt"
        else -> "+2 pt"
    }
}

object StampFontMetrics {
    fun settingsPreviewSp(preset: StampPreset, step: Int = 0): Int =
        (baseSettingsPreviewSp(preset) + step.coerceIn(StampFontSizeSteps.MIN, StampFontSizeSteps.MAX))
            .coerceAtLeast(8)

    fun overlayPreviewSp(preset: StampPreset, step: Int = 0): Int =
        (baseOverlayPreviewSp(preset) + step.coerceIn(StampFontSizeSteps.MIN, StampFontSizeSteps.MAX))
            .coerceAtLeast(8)

    fun renderScale(preset: StampPreset, step: Int = 0): Float {
        val base = baseSettingsPreviewSp(preset).toFloat()
        val adjusted = settingsPreviewSp(preset, step).toFloat()
        return (adjusted / base).coerceIn(0.5f, 2f)
    }

    private fun baseSettingsPreviewSp(preset: StampPreset): Int = when (preset) {
        StampPreset.DVR, StampPreset.LCD_PANEL -> 16
        StampPreset.PHOTO_CLASSIC -> 18
        else -> 17
    }

    private fun baseOverlayPreviewSp(preset: StampPreset): Int = when (preset) {
        StampPreset.DVR, StampPreset.LCD_PANEL -> 14
        StampPreset.PHOTO_CLASSIC -> 16
        else -> 15
    }
}

object StampPresetDefaults {
    fun forPreset(preset: StampPreset): StampAppearance = when (preset) {
        StampPreset.INDUSTRIAL -> StampAppearance(
            preset = preset,
            fontFamily = StampFontFamily.SANS,
            textColorArgb = 0xFFFFD23C.toInt(),
            outlineEnabled = true,
            outlineColorArgb = 0xCC000000.toInt(),
        )
        StampPreset.DVR -> StampAppearance(
            preset = preset,
            fontFamily = StampFontFamily.MONO,
            textColorArgb = 0xFF33FF88.toInt(),
            outlineEnabled = false,
            outlineColorArgb = 0xCC000000.toInt(),
        )
        StampPreset.DASHCAM -> StampAppearance(
            preset = preset,
            fontFamily = StampFontFamily.CONDENSED,
            textColorArgb = 0xFFFFFFFF.toInt(),
            outlineEnabled = true,
            outlineColorArgb = 0xE6000000.toInt(),
        )
        StampPreset.PHOTO_CLASSIC -> StampAppearance(
            preset = preset,
            fontFamily = StampFontFamily.SERIF,
            textColorArgb = 0xFFFF3333.toInt(),
            outlineEnabled = false,
            outlineColorArgb = 0xCC000000.toInt(),
        )
        StampPreset.MINIMAL -> StampAppearance(
            preset = preset,
            fontFamily = StampFontFamily.SANS,
            textColorArgb = 0xFFFFFFFF.toInt(),
            outlineEnabled = true,
            outlineColorArgb = 0x80000000.toInt(),
        )
        StampPreset.LCD_PANEL -> StampAppearance(
            preset = preset,
            fontFamily = StampFontFamily.MONO,
            textColorArgb = 0xFFFFB000.toInt(),
            outlineEnabled = true,
            outlineColorArgb = 0xFF1A1200.toInt(),
        )
    }

    val textColorPalette: List<Int> = listOf(
        0xFFFFD23C.toInt(),
        0xFFFFFFFF.toInt(),
        0xFF33FF88.toInt(),
        0xFFFF3333.toInt(),
        0xFFFFB000.toInt(),
        0xFF00D4FF.toInt(),
        0xFFFF66CC.toInt(),
        0xFF000000.toInt(),
    )
}
