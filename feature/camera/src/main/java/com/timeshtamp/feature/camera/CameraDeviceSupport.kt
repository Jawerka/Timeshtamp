package com.timeshtamp.feature.camera

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner

/** How we keep the lens on distant subjects without continuous AF hunting. */
enum class DefaultFocusStrategy {
    /** Hardware fixed-focus lens — no AF overrides needed. */
    FIXED_LENS,
    /** Manual infinity: AF off + focus distance 0. */
    FIXED_INFINITY,
    /** Extended depth of field when the HAL exposes it. */
    EDOF,
    /** CameraX / HAL default continuous picture AF. */
    CONTINUOUS,
}

data class QualityCaptureHints(
    val edgeMode: Int? = null,
    val noiseReductionMode: Int? = null,
)

object CameraDeviceSupport {
    fun resolveDefaultFocusStrategy(
        availableAfModes: IntArray?,
        minimumFocusDistance: Float?,
    ): DefaultFocusStrategy {
        val modes = availableAfModes?.toSet().orEmpty()
        if (minimumFocusDistance == 0f) {
            return DefaultFocusStrategy.FIXED_LENS
        }
        if (CaptureRequest.CONTROL_AF_MODE_OFF in modes) {
            return DefaultFocusStrategy.FIXED_INFINITY
        }
        if (CaptureRequest.CONTROL_AF_MODE_EDOF in modes) {
            return DefaultFocusStrategy.EDOF
        }
        return DefaultFocusStrategy.CONTINUOUS
    }

    fun resolveQualityCaptureHints(
        availableEdgeModes: IntArray?,
        availableNoiseReductionModes: IntArray?,
    ): QualityCaptureHints {
        val edgeModes = availableEdgeModes?.toSet().orEmpty()
        val nrModes = availableNoiseReductionModes?.toSet().orEmpty()
        return QualityCaptureHints(
            edgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY.takeIf { it in edgeModes },
            noiseReductionMode = CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
                .takeIf { it in nrModes },
        )
    }

    fun readDefaultFocusStrategy(cameraInfo: CameraInfo): DefaultFocusStrategy {
        val camera2Info = Camera2CameraInfo.from(cameraInfo)
        val afModes = camera2Info.getCameraCharacteristic(
            CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES,
        )
        val minFocus = camera2Info.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE,
        )
        return resolveDefaultFocusStrategy(afModes, minFocus)
    }

    fun readQualityCaptureHints(cameraInfo: CameraInfo): QualityCaptureHints {
        val camera2Info = Camera2CameraInfo.from(cameraInfo)
        return resolveQualityCaptureHints(
            availableEdgeModes = camera2Info.getCameraCharacteristic(
                CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES,
            ),
            availableNoiseReductionModes = camera2Info.getCameraCharacteristic(
                CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES,
            ),
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applySessionCaptureOptions(
        camera: Camera,
        focusStrategy: DefaultFocusStrategy,
        qualityHints: QualityCaptureHints,
        applyFocus: Boolean = true,
    ) {
        if (applyFocus) {
            camera.cameraControl.cancelFocusAndMetering()
        }
        val camera2Control = Camera2CameraControl.from(camera.cameraControl)
        camera2Control.captureRequestOptions = buildCaptureRequestOptions(
            focusStrategy = focusStrategy,
            qualityHints = qualityHints,
            applyFocus = applyFocus,
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun buildCaptureRequestOptions(
        focusStrategy: DefaultFocusStrategy,
        qualityHints: QualityCaptureHints,
        applyFocus: Boolean,
    ): CaptureRequestOptions {
        val builder = CaptureRequestOptions.Builder()
        if (applyFocus) {
            when (focusStrategy) {
                DefaultFocusStrategy.FIXED_LENS,
                DefaultFocusStrategy.CONTINUOUS,
                -> {
                    builder
                        .clearCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE)
                        .clearCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE)
                }
                DefaultFocusStrategy.FIXED_INFINITY -> {
                    builder
                        .setCaptureRequestOption(
                            CaptureRequest.CONTROL_AF_MODE,
                            CaptureRequest.CONTROL_AF_MODE_OFF,
                        )
                        .setCaptureRequestOption(
                            CaptureRequest.LENS_FOCUS_DISTANCE,
                            0f,
                        )
                }
                DefaultFocusStrategy.EDOF -> {
                    builder
                        .setCaptureRequestOption(
                            CaptureRequest.CONTROL_AF_MODE,
                            CaptureRequest.CONTROL_AF_MODE_EDOF,
                        )
                        .clearCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE)
                }
            }
        } else {
            builder
                .clearCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE)
                .clearCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE)
        }
        qualityHints.edgeMode?.let {
            builder.setCaptureRequestOption(CaptureRequest.EDGE_MODE, it)
        }
        qualityHints.noiseReductionMode?.let {
            builder.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, it)
        }
        return builder.build()
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applyDefaultFocus(
        camera: Camera,
        strategy: DefaultFocusStrategy,
        qualityHints: QualityCaptureHints = QualityCaptureHints(),
    ) {
        applySessionCaptureOptions(
            camera = camera,
            focusStrategy = strategy,
            qualityHints = qualityHints,
            applyFocus = true,
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun clearCamera2FocusOverrides(
        camera: Camera,
        qualityHints: QualityCaptureHints,
        focusStrategy: DefaultFocusStrategy,
    ) {
        applySessionCaptureOptions(
            camera = camera,
            focusStrategy = focusStrategy,
            qualityHints = qualityHints,
            applyFocus = false,
        )
    }

    /**
     * Prefer full-sensor bind (no ViewPort crop) for maximum capture resolution;
     * fall back to ViewPort grouping on OEMs that require it.
     */
    fun bindCameraUseCases(
        provider: ProcessCameraProvider,
        lifecycleOwner: LifecycleOwner,
        selector: androidx.camera.core.CameraSelector,
        preview: Preview,
        imageCapture: ImageCapture,
        viewPort: ViewPort?,
    ): Camera {
        runCatching {
            return provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        }
        if (viewPort != null) {
            val group = UseCaseGroup.Builder()
                .addUseCase(preview)
                .addUseCase(imageCapture)
                .setViewPort(viewPort)
                .build()
            return provider.bindToLifecycle(lifecycleOwner, selector, group)
        }
        throw IllegalStateException("Не удалось подключить камеру")
    }
}
