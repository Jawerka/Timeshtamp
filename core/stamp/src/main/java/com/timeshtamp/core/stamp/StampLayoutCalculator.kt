package com.timeshtamp.core.stamp

import android.graphics.Paint
import android.graphics.Rect
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampLayoutMath
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object StampLayoutCalculator {
    data class MeasuredText(
        val textSizePx: Float,
        val textWidthPx: Float,
        val textHeightPx: Float,
    )

    data class Layout(
        val measured: MeasuredText,
        val xPx: Float,
        val yBaselinePx: Float,
    ) {
        val yTopPx: Float get() = yBaselinePx - measured.textHeightPx
    }

    fun layout(
        text: String,
        imageWidth: Float,
        imageHeight: Float,
        appearance: StampAppearance,
    ): Layout = layout(text, imageWidth, imageHeight, StampStyleMapper.fromAppearance(appearance))

    fun layout(
        text: String,
        imageWidth: Float,
        imageHeight: Float,
        style: StampStyle,
    ): Layout {
        val measured = measureText(text, imageWidth, imageHeight, style)
        val position = StampLayoutMath.computePosition(
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            textWidth = measured.textWidthPx,
            textHeight = measured.textHeightPx,
            insetRightPercent = style.insetRightPercent,
            insetBottomPercent = style.insetBottomPercent,
        )
        return Layout(
            measured = measured,
            xPx = position.x,
            yBaselinePx = position.yBaseline,
        )
    }

    fun measureText(
        text: String,
        imageWidth: Float,
        imageHeight: Float,
        appearance: StampAppearance,
    ): MeasuredText = measureText(text, imageWidth, imageHeight, StampStyleMapper.fromAppearance(appearance))

    fun measureText(
        text: String,
        imageWidth: Float,
        imageHeight: Float,
        style: StampStyle,
    ): MeasuredText {
        val mult = if (imageWidth > imageHeight) sqrt(imageWidth / imageHeight) else 1f
        val targetHeight = max(style.minFontSizePx, imageHeight * style.heightPercent * mult)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = style.typeface
            textSize = targetHeight * 1.1f
        }
        paint.textSize = chooseFontSize(paint, text, targetHeight, style.minFontSizePx)

        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        return MeasuredText(
            textSizePx = paint.textSize,
            textWidthPx = paint.measureText(text),
            textHeightPx = bounds.height().toFloat().coerceAtLeast(1f),
        )
    }

    internal fun chooseFontSize(
        paint: Paint,
        text: String,
        targetPx: Float,
        minFontSize: Float,
    ): Float {
        var size = max(minFontSize, targetPx * 1.1f).coerceIn(6f, 500f)
        for (_i in 0 until 120) {
            paint.textSize = size
            val bounds = Rect()
            paint.getTextBounds(text, 0, text.length, bounds)
            val textHeight = bounds.height().toFloat().takeIf { it > 0 } ?: size
            if (abs(textHeight - targetPx) <= 2f) {
                return size
            }
            size = if (textHeight > targetPx) max(6f, size - 1f) else min(500f, size + 1f)
        }
        return size
    }
}
