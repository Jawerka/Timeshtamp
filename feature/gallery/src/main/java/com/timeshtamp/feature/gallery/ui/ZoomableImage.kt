package com.timeshtamp.feature.gallery.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import coil.compose.AsyncImage

private const val MinScale = 1f
private const val MaxScale = 5f
private const val DoubleTapScale = 2.5f
private const val ZoomedThreshold = MinScale + 0.01f

internal object ZoomableImageMath {
    fun clampOffset(raw: Offset, layoutSize: IntSize, scale: Float): Offset {
        if (layoutSize == IntSize.Zero || scale <= MinScale) return Offset.Zero
        val maxX = (layoutSize.width * (scale - MinScale)) / 2f
        val maxY = (layoutSize.height * (scale - MinScale)) / 2f
        if (maxX <= 0f && maxY <= 0f) return Offset.Zero
        return Offset(
            x = if (maxX > 0f) raw.x.coerceIn(-maxX, maxX) else 0f,
            y = if (maxY > 0f) raw.y.coerceIn(-maxY, maxY) else 0f,
        )
    }
}

@Composable
fun ZoomableImage(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    onZoomChanged: (Boolean) -> Unit = {},
) {
    var scale by remember(model) { mutableFloatStateOf(MinScale) }
    var offset by remember(model) { mutableStateOf(Offset.Zero) }
    var layoutSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(model) {
        onZoomChanged(false)
    }

    LaunchedEffect(scale) {
        onZoomChanged(scale > ZoomedThreshold)
    }

    fun applyScale(newScale: Float, focal: Offset = Offset.Zero) {
        val clamped = newScale.coerceIn(MinScale, MaxScale)
        if (clamped <= MinScale) {
            scale = MinScale
            offset = Offset.Zero
            return
        }

        if (layoutSize != IntSize.Zero && focal.isSpecified) {
            val center = Offset(layoutSize.width / 2f, layoutSize.height / 2f)
            if (scale > MinScale) {
                val focus = focal - center
                val scaleFactor = clamped / scale
                offset = (offset - focus) * scaleFactor + focus
            } else {
                val delta = center - focal
                offset = ZoomableImageMath.clampOffset(delta * 0.5f, layoutSize, clamped)
            }
        }

        scale = clamped
        offset = ZoomableImageMath.clampOffset(offset, layoutSize, clamped)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { layoutSize = it }
            .pointerInput(model, layoutSize) {
                if (layoutSize == IntSize.Zero) return@pointerInput

                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        val shouldTransform = scale > MinScale || pressedCount >= 2
                        if (!shouldTransform) {
                            if (!event.changes.any { it.pressed }) return@awaitEachGesture
                            continue
                        }

                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val centroid = event.calculateCentroid(useCurrent = true)
                        val priorScale = scale
                        val newScale = (scale * zoomChange).coerceIn(MinScale, MaxScale)

                        if (newScale <= MinScale) {
                            scale = MinScale
                            offset = Offset.Zero
                        } else {
                            if (zoomChange != 1f && centroid.isSpecified) {
                                val center = Offset(layoutSize.width / 2f, layoutSize.height / 2f)
                                val focus = centroid - center
                                val scaleFactor = newScale / priorScale.coerceAtLeast(MinScale)
                                offset = (offset - focus) * scaleFactor + focus
                            }
                            if (priorScale > MinScale && panChange.isSpecified) {
                                offset = ZoomableImageMath.clampOffset(
                                    offset + panChange,
                                    layoutSize,
                                    newScale,
                                )
                            } else {
                                offset = ZoomableImageMath.clampOffset(offset, layoutSize, newScale)
                            }
                            scale = newScale
                        }

                        event.changes.forEach { change ->
                            if (change.pressed) change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(model) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tapOffset ->
                        if (scale > MinScale + 0.05f) {
                            applyScale(MinScale)
                        } else {
                            applyScale(DoubleTapScale, tapOffset)
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}
