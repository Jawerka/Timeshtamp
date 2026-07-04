package com.timeshtamp.feature.camera.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.timeshtamp.core.ui.TimeshtampDimens

private val FocusStrokeWidth = 2.dp
private val FocusCornerArm = 18.dp

@Composable
fun FocusIndicator(
    xPx: Float,
    yPx: Float,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (visible) 120 else 400),
        label = "focusAlpha",
    )
    if (alpha <= 0.01f) return

    val ringSize = TimeshtampDimens.focusRingSize
    val ringRadiusPx = with(LocalDensity.current) { ringSize.toPx() / 2f }

    Canvas(
        modifier = modifier
            .offset {
                IntOffset(
                    (xPx - ringRadiusPx).toInt(),
                    (yPx - ringRadiusPx).toInt(),
                )
            }
            .size(ringSize),
    ) {
        val arm = FocusCornerArm.toPx()
        val stroke = FocusStrokeWidth.toPx()
        val color = Color.White.copy(alpha = alpha)
        val style = Stroke(width = stroke, cap = StrokeCap.Square)

        drawCornerBracket(
            corner = Offset.Zero,
            armX = arm,
            armY = arm,
            color = color,
            style = style,
        )
        drawCornerBracket(
            corner = Offset(size.width, 0f),
            armX = -arm,
            armY = arm,
            color = color,
            style = style,
        )
        drawCornerBracket(
            corner = Offset(0f, size.height),
            armX = arm,
            armY = -arm,
            color = color,
            style = style,
        )
        drawCornerBracket(
            corner = Offset(size.width, size.height),
            armX = -arm,
            armY = -arm,
            color = color,
            style = style,
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCornerBracket(
    corner: Offset,
    armX: Float,
    armY: Float,
    color: Color,
    style: Stroke,
) {
    val path = Path().apply {
        moveTo(corner.x, corner.y + armY)
        lineTo(corner.x, corner.y)
        lineTo(corner.x + armX, corner.y)
    }
    drawPath(path, color, style = style)
}
