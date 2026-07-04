package com.timeshtamp.core.domain

import kotlin.math.max

object StampLayoutLimits {
    const val INSET_MIN = 0f
    const val INSET_MAX = 0.5f
}

object StampLayoutMath {
    data class Position(val x: Float, val yBaseline: Float)

    fun computePosition(
        imageWidth: Float,
        imageHeight: Float,
        textWidth: Float,
        textHeight: Float,
        insetRightPercent: Float,
        insetBottomPercent: Float,
    ): Position {
        val rightInset = imageWidth *
            insetRightPercent.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
        val bottomInset = imageHeight *
            insetBottomPercent.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
        val xUpper = max(0f, imageWidth - textWidth)
        val yLower = textHeight.coerceAtMost(imageHeight)
        val yUpper = textHeight.coerceAtLeast(imageHeight)
        val x = (imageWidth - textWidth - rightInset).coerceIn(0f, xUpper)
        val yBaselineRaw = imageHeight - bottomInset
        val yBaseline = if (yLower <= yUpper) {
            yBaselineRaw.coerceIn(yLower, yUpper)
        } else {
            yBaselineRaw.coerceIn(yUpper, yLower)
        }
        return Position(
            x = x,
            yBaseline = yBaseline,
        )
    }
}

object StampLayoutMigration {
    private val legacyAnchors = setOf(
        "BOTTOM_RIGHT",
        "BOTTOM_LEFT",
        "TOP_RIGHT",
        "TOP_LEFT",
        "BOTTOM_CENTER",
    )

    fun isLegacyAnchorField(value: String): Boolean = value in legacyAnchors

    fun fromLegacy(
        anchor: String,
        marginPercent: Float,
        offsetXPercent: Float,
        offsetYPercent: Float,
    ): Pair<Float, Float> {
        val margin = marginPercent.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
        val offsetX = offsetXPercent.coerceIn(-0.2f, 0.2f)
        val offsetY = offsetYPercent.coerceIn(-0.2f, 0.2f)
        return when (anchor) {
            "BOTTOM_RIGHT" -> {
                (margin - offsetX).coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX) to
                    (margin - offsetY).coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
            }
            "BOTTOM_LEFT" -> margin to (margin - offsetY).coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
            "TOP_RIGHT" -> (margin - offsetX).coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX) to margin
            "TOP_LEFT" -> margin to margin
            "BOTTOM_CENTER" -> margin to (margin - offsetY).coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
            else -> margin to margin
        }
    }
}
