package com.timeshtamp.core.domain

import kotlin.math.roundToInt
import java.util.Locale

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
        const val MIN_SIZE_KB = 300
        const val MAX_SIZE_KB = 1500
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
            if (kb < 1024) return "$kb КБ"
            val mb = kb / 1024.0
            return if (mb % 1.0 < 0.05) {
                "${mb.toInt()} МБ"
            } else {
                String.format(Locale.US, "%.1f МБ", mb)
            }
        }

        fun formatOutputMegapixels(value: Float): String {
            return if (value % 1f < 0.05f) {
                "${value.toInt()} МП"
            } else {
                String.format(Locale.US, "%.1f МП", value)
            }
        }

        fun formatOutputSize(bytes: Long): String {
            if (bytes < 1024) return "$bytes Б"
            val kb = (bytes + 1023) / 1024
            if (kb < 1024) return "$kb КБ"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb % 1.0 < 0.05) {
                "${mb.toInt()} МБ"
            } else {
                String.format(Locale.US, "%.1f МБ", mb)
            }
        }

        fun formatOutputSize(bytes: Int): String = formatOutputSize(bytes.toLong())

        fun formatSummary(megapixels: Float, bytes: Long): String {
            return "Сжато: ${formatOutputMegapixels(megapixels)}, ${formatOutputSize(bytes)}"
        }

        fun formatSummary(megapixels: Float, bytes: Int): String =
            formatSummary(megapixels, bytes.toLong())

        fun formatSummaryWithLimitWarning(
            megapixels: Float,
            bytes: Int,
            targetSizeKb: Int,
        ): String {
            return formatSummaryWithLimitWarning(megapixels, bytes.toLong(), targetSizeKb)
        }

        fun formatSummaryWithLimitWarning(
            megapixels: Float,
            bytes: Long,
            targetSizeKb: Int,
        ): String {
            val summary = formatSummary(megapixels, bytes)
            val limit = formatSizeKb(targetSizeKb)
            return "$summary (выше лимита $limit)"
        }
    }
}
