package com.timeshtamp.core.domain

import kotlin.math.roundToInt

data class StampCompressionSettings(
    val targetMegapixels: Float = DEFAULT_TARGET_MEGAPIXELS,
    val targetSizeKb: Int = DEFAULT_TARGET_SIZE_KB,
) {
    fun normalized(): StampCompressionSettings = StampCompressionSettings(
        targetMegapixels = targetMegapixels.coerceIn(MIN_MEGAPIXELS, MAX_MEGAPIXELS),
        targetSizeKb = targetSizeKb.coerceIn(MIN_SIZE_KB, MAX_SIZE_KB),
    )

    val targetSizeBytes: Int
        get() = normalized().targetSizeKb * 1024

    val targetPixels: Long
        get() = (normalized().targetMegapixels * 1_000_000f).roundToInt().toLong()

    companion object {
        const val MIN_MEGAPIXELS = 2f
        const val MAX_MEGAPIXELS = 10f
        const val MEGAPIXEL_STEP = 0.5f
        const val MIN_SIZE_KB = 100
        const val MAX_SIZE_KB = 1024
        const val SIZE_STEP_KB = 50
        const val DEFAULT_TARGET_MEGAPIXELS = 5f
        const val DEFAULT_TARGET_SIZE_KB = 400

        fun megapixelSliderSteps(): Int =
            ((MAX_MEGAPIXELS - MIN_MEGAPIXELS) / MEGAPIXEL_STEP).roundToInt() - 1

        fun sizeSliderSteps(): Int =
            ((MAX_SIZE_KB - MIN_SIZE_KB) / SIZE_STEP_KB) - 1

        fun snapMegapixels(value: Float): Float {
            val steps = ((value - MIN_MEGAPIXELS) / MEGAPIXEL_STEP).roundToInt()
            return (MIN_MEGAPIXELS + steps * MEGAPIXEL_STEP)
                .coerceIn(MIN_MEGAPIXELS, MAX_MEGAPIXELS)
        }

        fun snapSizeKb(value: Float): Int {
            val steps = ((value - MIN_SIZE_KB) / SIZE_STEP_KB).roundToInt()
            return (MIN_SIZE_KB + steps * SIZE_STEP_KB)
                .coerceIn(MIN_SIZE_KB, MAX_SIZE_KB)
        }

        fun formatMegapixels(value: Float): String {
            val normalized = snapMegapixels(value)
            return if (normalized % 1f == 0f) {
                "${normalized.toInt()} МП"
            } else {
                String.format("%.1f МП", normalized)
            }
        }

        fun formatSizeKb(value: Int): String {
            val kb = snapSizeKb(value.toFloat())
            return if (kb >= 1024) {
                "1 МБ"
            } else {
                "$kb КБ"
            }
        }

        fun formatOutputMegapixels(value: Float): String {
            return if (value % 1f < 0.05f) {
                "${value.toInt()} МП"
            } else {
                String.format("%.1f МП", value)
            }
        }

        fun formatOutputSize(bytes: Int): String {
            val kb = (bytes + 1023) / 1024
            return if (kb >= 1024) {
                "1 МБ"
            } else {
                "$kb КБ"
            }
        }

        fun formatSummary(megapixels: Float, bytes: Int): String {
            return "Сжато: ${formatOutputMegapixels(megapixels)}, ${formatOutputSize(bytes)}"
        }

        fun formatSummaryWithLimitWarning(
            megapixels: Float,
            bytes: Int,
            targetSizeKb: Int,
        ): String {
            val summary = formatSummary(megapixels, bytes)
            val limit = formatSizeKb(targetSizeKb)
            return "$summary (выше лимита $limit)"
        }
    }
}
