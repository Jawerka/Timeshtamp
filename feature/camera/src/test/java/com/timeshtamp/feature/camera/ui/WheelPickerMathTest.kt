package com.timeshtamp.feature.camera.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression: wheel picker must snap to center item, not last padded index.
 */
class WheelPickerMathTest {
    private val paddingCount = 2

    @Test
    fun centeredDataIndex_picksClosestToViewportCenter() {
        val index = WheelPickerMath.centeredDataIndex(
            visibleItemIndices = listOf(0, 1, 2, 3, 4),
            visibleItemCenterOffsets = listOf(10, 60, 110, 160, 210),
            viewportCenter = 105,
            paddingCount = paddingCount,
            itemCount = 3,
            fallback = 0,
        )
        assertEquals(0, index)
    }

    @Test
    fun centeredDataIndex_lastRealItem_notPadding() {
        val index = WheelPickerMath.centeredDataIndex(
            visibleItemIndices = listOf(3, 4, 5, 6),
            visibleItemCenterOffsets = listOf(80, 130, 180, 230),
            viewportCenter = 225,
            paddingCount = paddingCount,
            itemCount = 5,
            fallback = 0,
        )
        assertEquals(4, index)
    }

    @Test
    fun centeredDataIndex_emptyVisible_returnsFallback() {
        val index = WheelPickerMath.centeredDataIndex(
            visibleItemIndices = emptyList(),
            visibleItemCenterOffsets = emptyList(),
            viewportCenter = 100,
            paddingCount = paddingCount,
            itemCount = 10,
            fallback = 3,
        )
        assertEquals(3, index)
    }

    @Test
    fun centeredDataIndex_clampsToItemRange() {
        val index = WheelPickerMath.centeredDataIndex(
            visibleItemIndices = listOf(0),
            visibleItemCenterOffsets = listOf(100),
            viewportCenter = 100,
            paddingCount = paddingCount,
            itemCount = 2,
            fallback = 0,
        )
        assertEquals(0, index)
    }
}
