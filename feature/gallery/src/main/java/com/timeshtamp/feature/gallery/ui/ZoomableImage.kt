package com.timeshtamp.feature.gallery.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import coil.compose.AsyncImage

@Composable
fun ZoomableImage(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    onZoomChanged: (Boolean) -> Unit = {},
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var layoutSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(raw: Offset, currentScale: Float): Offset {
        if (layoutSize == IntSize.Zero || currentScale <= 1f) return Offset.Zero
        val maxX = (layoutSize.width * (currentScale - 1f)) / 2f
        val maxY = (layoutSize.height * (currentScale - 1f)) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY),
        )
    }

    fun applyScale(newScale: Float, focal: Offset = Offset.Zero) {
        val clamped = newScale.coerceIn(1f, 5f)
        if (clamped <= 1f) {
            scale = 1f
            offset = Offset.Zero
            onZoomChanged(false)
            return
        }
        scale = clamped
        offset = clampOffset(offset, clamped)
        onZoomChanged(true)
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        applyScale(scale * zoomChange)
        if (scale > 1f) {
            offset = clampOffset(offset + panChange, scale)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { layoutSize = it },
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
                }
                .then(
                    if (scale > 1.01f) {
                        Modifier.transformable(state = transformState)
                    } else {
                        Modifier
                    },
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onDoubleTap = { tapOffset ->
                            if (scale > 1.05f) {
                                applyScale(1f)
                            } else {
                                applyScale(2.5f, tapOffset)
                                if (layoutSize != IntSize.Zero) {
                                    val center = Offset(
                                        layoutSize.width / 2f,
                                        layoutSize.height / 2f,
                                    )
                                    val delta = center - tapOffset
                                    offset = clampOffset(delta * 0.5f, 2.5f)
                                }
                            }
                        },
                    )
                },
        )
    }
}
