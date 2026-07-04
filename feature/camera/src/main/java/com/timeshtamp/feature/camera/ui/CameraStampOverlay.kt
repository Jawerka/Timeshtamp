package com.timeshtamp.feature.camera.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.ui.components.StampOverlayText
import com.timeshtamp.feature.camera.CameraStampMapper
import kotlin.math.roundToInt

/** 20% transparency on viewfinder stamp (80% opacity). */
private const val ViewfinderContentAlpha = 0.8f

/** Fixed 2 px black outline on viewfinder; offsets use ±2 at step 1. */
private const val ViewfinderOutlineStepPx = 1f

@Composable
fun CameraStampOverlay(
    text: String,
    appearance: StampAppearance,
    viewWidthPx: Float,
    viewHeightPx: Float,
    modifier: Modifier = Modifier,
) {
    if (viewWidthPx <= 0f || viewHeightPx <= 0f) return

    val placement = remember(text, appearance, viewWidthPx, viewHeightPx) {
        CameraStampMapper.mapToView(
            text = text,
            appearance = appearance,
            viewWidthPx = viewWidthPx,
            viewHeightPx = viewHeightPx,
        )
    } ?: return

    Box(modifier = modifier) {
        StampOverlayText(
            text = text,
            appearance = appearance,
            fontSizePx = placement.fontSizePx,
            outlineStepPx = ViewfinderOutlineStepPx,
            outlineColorOverride = Color.Black,
            forceOutline = true,
            contentAlpha = ViewfinderContentAlpha,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    IntOffset(0, placement.yTopPx.roundToInt())
                },
        )
    }
}
