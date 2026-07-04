package com.timeshtamp.core.stamp

import kotlin.math.max
import kotlin.math.min

object PreviewCoordinateMapper {
    enum class ScaleType {
        /** Full frame visible, letterboxing allowed — no digital zoom. */
        FIT_CENTER,
        FILL_CENTER,
    }

    data class Mapping(
        val scale: Float,
        val offsetX: Float,
        val offsetY: Float,
    )

    fun compute(
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        scaleType: ScaleType = ScaleType.FIT_CENTER,
    ): Mapping {
        require(viewWidth > 0f && viewHeight > 0f && imageWidth > 0f && imageHeight > 0f) {
            "Dimensions must be positive"
        }
        val scaleX = viewWidth / imageWidth
        val scaleY = viewHeight / imageHeight
        val scale = when (scaleType) {
            ScaleType.FIT_CENTER -> min(scaleX, scaleY)
            ScaleType.FILL_CENTER -> max(scaleX, scaleY)
        }
        val scaledW = imageWidth * scale
        val scaledH = imageHeight * scale
        return Mapping(
            scale = scale,
            offsetX = (viewWidth - scaledW) / 2f,
            offsetY = (viewHeight - scaledH) / 2f,
        )
    }

    fun mapX(imageX: Float, mapping: Mapping): Float = imageX * mapping.scale + mapping.offsetX

    fun mapY(imageY: Float, mapping: Mapping): Float = imageY * mapping.scale + mapping.offsetY
}
