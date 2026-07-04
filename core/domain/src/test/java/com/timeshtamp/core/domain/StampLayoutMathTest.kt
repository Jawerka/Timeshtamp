package com.timeshtamp.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StampLayoutMathTest {
    @Test
    fun insetRight_increasesDistanceFromRightEdge() {
        val tight = StampLayoutMath.computePosition(
            imageWidth = 1000f,
            imageHeight = 1500f,
            textWidth = 200f,
            textHeight = 40f,
            insetRightPercent = 0f,
            insetBottomPercent = 0.04f,
        )
        val loose = StampLayoutMath.computePosition(
            imageWidth = 1000f,
            imageHeight = 1500f,
            textWidth = 200f,
            textHeight = 40f,
            insetRightPercent = 0.1f,
            insetBottomPercent = 0.04f,
        )
        assertTrue(loose.x < tight.x)
    }

    @Test
    fun insetBottom_increasesDistanceFromBottomEdge() {
        val tight = StampLayoutMath.computePosition(
            imageWidth = 1000f,
            imageHeight = 1500f,
            textWidth = 200f,
            textHeight = 40f,
            insetRightPercent = 0.04f,
            insetBottomPercent = 0f,
        )
        val loose = StampLayoutMath.computePosition(
            imageWidth = 1000f,
            imageHeight = 1500f,
            textWidth = 200f,
            textHeight = 40f,
            insetRightPercent = 0.04f,
            insetBottomPercent = 0.1f,
        )
        assertTrue(loose.yBaseline < tight.yBaseline)
    }

    @Test
    fun computePosition_tinyCanvas_doesNotThrow() {
        val position = StampLayoutMath.computePosition(
            imageWidth = 1f,
            imageHeight = 1f,
            textWidth = 200f,
            textHeight = 58f,
            insetRightPercent = 0.04f,
            insetBottomPercent = 0.04f,
        )
        assertEquals(0f, position.x)
        assertEquals(1f, position.yBaseline)
    }
}
