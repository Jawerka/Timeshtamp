package com.timeshtamp.feature.camera.ui

import kotlin.math.abs

/**
 * Pure wheel-picker index math (padding items + snap-to-center).
 */
object WheelPickerMath {
    fun centeredDataIndex(
        visibleItemIndices: List<Int>,
        visibleItemCenterOffsets: List<Int>,
        viewportCenter: Int,
        paddingCount: Int,
        itemCount: Int,
        fallback: Int,
    ): Int {
        if (visibleItemIndices.isEmpty() || itemCount == 0) return fallback
        val closest = visibleItemIndices.indices.minByOrNull { i ->
            abs(visibleItemCenterOffsets[i] - viewportCenter)
        } ?: return fallback
        return (visibleItemIndices[closest] - paddingCount).coerceIn(0, itemCount - 1)
    }
}
