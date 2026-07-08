package com.timeshtamp.core.stamp

import android.graphics.Bitmap
import com.timeshtamp.core.domain.StampCompressionSettings

data class CompressionTarget(
    val megapixels: Float,
    val maxBytes: Int,
    val minQuality: Int = StampCompressionEncoder.MIN_JPEG_QUALITY,
)

data class CompressionResult(
    val jpegBytes: ByteArray,
    val outputMegapixels: Float,
    val outputBytes: Int,
    val iterations: Int,
    val targetMet: Boolean,
)

class CompressionSizeException(
    val maxBytes: Int,
) : IllegalStateException("Не удалось уложиться в ${maxBytes / 1024} КБ")

object StampCompressionEncoder {
    const val MIN_JPEG_QUALITY = 95
    const val MIN_FLOOR_MEGAPIXELS = 1f
    private const val PREDICTION_SAFETY = 0.92f
    private const val MAX_ITERATIONS = 8
    private const val BINARY_SEARCH_EPSILON = 0.05f

    fun compress(bitmap: Bitmap, settings: StampCompressionSettings): CompressionResult {
        val normalized = settings.normalized()
        return compress(
            bitmap = bitmap,
            target = CompressionTarget(
                megapixels = normalized.targetMegapixels,
                maxBytes = normalized.targetSizeBytes,
            ),
        )
    }

    fun compress(bitmap: Bitmap, target: CompressionTarget): CompressionResult {
        val quality = target.minQuality.coerceAtLeast(MIN_JPEG_QUALITY)
        var iterations = 0
        var bestEffort: Attempt? = null

        val first = attemptEncode(bitmap, target.megapixels, quality)
        iterations++
        bestEffort = bestEffort.pickSmallest(first)
        if (first.bytes <= target.maxBytes) {
            return first.toResult(iterations, targetMet = true)
        }

        val predictedMp = predictMegapixels(
            attempt = first,
            targetBytes = target.maxBytes,
            upperBound = target.megapixels,
        )
        val predicted = attemptEncode(bitmap, predictedMp, quality)
        iterations++
        bestEffort = bestEffort.pickSmallest(predicted)
        if (predicted.bytes <= target.maxBytes) {
            return refineUpward(
                source = bitmap,
                best = predicted,
                lowerBound = predicted.outputMegapixels,
                upperBound = target.megapixels,
                targetBytes = target.maxBytes,
                quality = quality,
                iterations = iterations,
            )
        }

        var low = MIN_FLOOR_MEGAPIXELS
        var high = minOf(predicted.outputMegapixels, first.outputMegapixels)
        var best: Attempt? = null

        while (iterations < MAX_ITERATIONS && high - low > BINARY_SEARCH_EPSILON) {
            val mid = (low + high) / 2f
            val attempt = attemptEncode(bitmap, mid, quality)
            iterations++
            bestEffort = bestEffort.pickSmallest(attempt)
            if (attempt.bytes <= target.maxBytes) {
                best = attempt
                low = mid
            } else {
                high = mid
            }
        }

        if (best != null) {
            return best.toResult(iterations, targetMet = true)
        }

        val floor = attemptEncode(bitmap, MIN_FLOOR_MEGAPIXELS, quality)
        iterations++
        bestEffort = bestEffort.pickSmallest(floor)
        if (floor.bytes <= target.maxBytes) {
            return floor.toResult(iterations, targetMet = true)
        }

        val fallback = bestEffort
            ?: throw CompressionSizeException(target.maxBytes)
        return fallback.toResult(iterations, targetMet = false)
    }

    private fun refineUpward(
        source: Bitmap,
        best: Attempt,
        lowerBound: Float,
        upperBound: Float,
        targetBytes: Int,
        quality: Int,
        iterations: Int,
    ): CompressionResult {
        var currentBest = best
        var currentIterations = iterations
        var low = lowerBound
        var high = upperBound

        while (currentIterations < MAX_ITERATIONS && high - low > BINARY_SEARCH_EPSILON) {
            val mid = (low + high) / 2f
            val attempt = attemptEncode(source, mid, quality)
            currentIterations++
            if (attempt.bytes <= targetBytes) {
                currentBest = attempt
                low = mid
            } else {
                high = mid
            }
        }

        return currentBest.toResult(currentIterations, targetMet = true)
    }

    private fun predictMegapixels(
        attempt: Attempt,
        targetBytes: Int,
        upperBound: Float,
    ): Float {
        val pixels = attempt.pixelCount.coerceAtLeast(1)
        val bytesPerPixel = attempt.bytes.toFloat() / pixels
        val predictedPixels = (targetBytes / bytesPerPixel) * PREDICTION_SAFETY
        val predictedMp = predictedPixels / 1_000_000f
        return predictedMp.coerceIn(MIN_FLOOR_MEGAPIXELS, upperBound)
    }

    private fun attemptEncode(bitmap: Bitmap, megapixels: Float, quality: Int): Attempt {
        val scaled = BitmapUtils.scaleToMegapixels(bitmap, megapixels)
        val jpeg = BitmapUtils.compressJpeg(scaled, quality)
        val pixelCount = scaled.width.toLong() * scaled.height
        val outputMp = pixelCount / 1_000_000f
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return Attempt(
            jpegBytes = jpeg,
            outputMegapixels = outputMp,
            bytes = jpeg.size,
            pixelCount = pixelCount,
        )
    }

    private fun Attempt?.pickSmallest(candidate: Attempt): Attempt {
        if (this == null) return candidate
        return if (candidate.bytes < bytes) candidate else this
    }

    private data class Attempt(
        val jpegBytes: ByteArray,
        val outputMegapixels: Float,
        val bytes: Int,
        val pixelCount: Long,
    ) {
        fun toResult(iterations: Int, targetMet: Boolean) = CompressionResult(
            jpegBytes = jpegBytes,
            outputMegapixels = outputMegapixels,
            outputBytes = bytes,
            iterations = iterations,
            targetMet = targetMet,
        )
    }
}
