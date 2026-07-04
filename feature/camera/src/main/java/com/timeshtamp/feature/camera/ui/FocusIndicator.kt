package com.timeshtamp.feature.camera.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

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

    Box(
        modifier = modifier
            .offset { IntOffset((xPx - 36f).toInt(), (yPx - 36f).toInt()) }
            .size(72.dp)
            .border(width = 2.dp, color = Color.White.copy(alpha = alpha)),
    )
}
