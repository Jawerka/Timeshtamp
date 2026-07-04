package com.timeshtamp.feature.camera

import android.hardware.camera2.CaptureRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraDeviceSupportTest {

    @Test
    fun fixedLens_whenMinimumFocusDistanceIsZero() {
        val strategy = CameraDeviceSupport.resolveDefaultFocusStrategy(
            availableAfModes = intArrayOf(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE),
            minimumFocusDistance = 0f,
        )
        assertEquals(DefaultFocusStrategy.FIXED_LENS, strategy)
    }

    @Test
    fun fixedInfinity_whenManualFocusSupported() {
        val strategy = CameraDeviceSupport.resolveDefaultFocusStrategy(
            availableAfModes = intArrayOf(
                CaptureRequest.CONTROL_AF_MODE_OFF,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
            ),
            minimumFocusDistance = 0.1f,
        )
        assertEquals(DefaultFocusStrategy.FIXED_INFINITY, strategy)
    }

    @Test
    fun edof_whenInfinityNotSupported() {
        val strategy = CameraDeviceSupport.resolveDefaultFocusStrategy(
            availableAfModes = intArrayOf(
                CaptureRequest.CONTROL_AF_MODE_EDOF,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
            ),
            minimumFocusDistance = 0.1f,
        )
        assertEquals(DefaultFocusStrategy.EDOF, strategy)
    }

    @Test
    fun continuous_whenOnlyStandardAfAvailable() {
        val strategy = CameraDeviceSupport.resolveDefaultFocusStrategy(
            availableAfModes = intArrayOf(
                CaptureRequest.CONTROL_AF_MODE_AUTO,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
            ),
            minimumFocusDistance = 0.1f,
        )
        assertEquals(DefaultFocusStrategy.CONTINUOUS, strategy)
    }

    @Test
    fun continuous_whenCapabilitiesUnknown() {
        val strategy = CameraDeviceSupport.resolveDefaultFocusStrategy(
            availableAfModes = null,
            minimumFocusDistance = null,
        )
        assertEquals(DefaultFocusStrategy.CONTINUOUS, strategy)
    }

    @Test
    fun qualityHints_useHighQualityWhenSupported() {
        val hints = CameraDeviceSupport.resolveQualityCaptureHints(
            availableEdgeModes = intArrayOf(
                CaptureRequest.EDGE_MODE_OFF,
                CaptureRequest.EDGE_MODE_HIGH_QUALITY,
            ),
            availableNoiseReductionModes = intArrayOf(
                CaptureRequest.NOISE_REDUCTION_MODE_OFF,
                CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,
            ),
        )
        assertEquals(CaptureRequest.EDGE_MODE_HIGH_QUALITY, hints.edgeMode)
        assertEquals(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY, hints.noiseReductionMode)
    }

    @Test
    fun qualityHints_emptyWhenUnsupported() {
        val hints = CameraDeviceSupport.resolveQualityCaptureHints(
            availableEdgeModes = intArrayOf(CaptureRequest.EDGE_MODE_OFF),
            availableNoiseReductionModes = null,
        )
        assertEquals(null, hints.edgeMode)
        assertEquals(null, hints.noiseReductionMode)
    }
}
