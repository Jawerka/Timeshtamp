package com.timeshtamp.core.stamp

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFormat
import java.time.LocalDateTime

object StampRenderer {
    private val outlineOffsets = listOf(
        -2 to 0, 2 to 0, 0 to -2, 0 to 2,
        -1 to -1, -1 to 1, 1 to -1, 1 to 1,
    )

    fun render(
        source: Bitmap,
        dateTime: LocalDateTime,
        appearance: StampAppearance,
    ): Bitmap = render(source, dateTime, StampStyleMapper.fromAppearance(appearance))

    fun render(source: Bitmap, dateTime: LocalDateTime, style: StampStyle): Bitmap {
        val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val text = StampFormat.format(dateTime)
        val width = mutable.width.toFloat()
        val height = mutable.height.toFloat()

        val layout = StampLayoutCalculator.layout(text, width, height, style)
        val x = layout.xPx
        val y = layout.yBaselinePx

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = style.typeface
            textSize = layout.measured.textSizePx
        }

        if (style.outlineEnabled) {
            val outlinePaint = Paint(paint).apply {
                color = style.outlineColor
                setStyle(Paint.Style.FILL)
            }
            for ((ox, oy) in outlineOffsets) {
                canvas.drawText(text, x + ox, y + oy, outlinePaint)
            }
        }

        paint.color = style.textColor
        canvas.drawText(text, x, y, paint)

        return mutable
    }
}
