package com.timeshtamp.feature.camera

import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.view.Surface
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

data class CameraSession(
    val imageCapture: ImageCapture,
    val camera: Camera,
    val cameraInfo: CameraInfo,
    val defaultFocusStrategy: DefaultFocusStrategy,
    val qualityHints: QualityCaptureHints,
)

object CameraController {
    private const val JPEG_CAPTURE_QUALITY = 100

    private val maxQualityResolutionSelector = ResolutionSelector.Builder()
        .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
        .build()

    @OptIn(ExperimentalCamera2Interop::class)
    suspend fun bindPreview(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
    ): CameraSession {
        val provider = context.getCameraProvider()
        val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
        val preview = Preview.Builder()
            .setResolutionSelector(maxQualityResolutionSelector)
            .setTargetRotation(rotation)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val imageCapture = buildMaxQualityImageCapture(rotation)
        val selector = resolveBackCameraSelector(provider)
        provider.unbindAll()
        val viewPort = previewView.getViewPort(rotation)
        val camera = CameraDeviceSupport.bindCameraUseCases(
            provider = provider,
            lifecycleOwner = lifecycleOwner,
            selector = selector,
            preview = preview,
            imageCapture = imageCapture,
            viewPort = viewPort,
        )
        val focusStrategy = runCatching {
            CameraDeviceSupport.readDefaultFocusStrategy(camera.cameraInfo)
        }.getOrDefault(DefaultFocusStrategy.CONTINUOUS)
        val qualityHints = runCatching {
            CameraDeviceSupport.readQualityCaptureHints(camera.cameraInfo)
        }.getOrDefault(QualityCaptureHints())
        val session = CameraSession(
            imageCapture = imageCapture,
            camera = camera,
            cameraInfo = camera.cameraInfo,
            defaultFocusStrategy = focusStrategy,
            qualityHints = qualityHints,
        )
        runCatching { restoreDefaultFocus(session) }
        return session
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun buildMaxQualityImageCapture(rotation: Int): ImageCapture {
        val builder = ImageCapture.Builder()
            .setResolutionSelector(maxQualityResolutionSelector)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setTargetRotation(rotation)
            .setJpegQuality(JPEG_CAPTURE_QUALITY)
        Camera2Interop.Extender(builder)
            .setCaptureRequestOption(CaptureRequest.JPEG_QUALITY, JPEG_CAPTURE_QUALITY.toByte())
        return builder.build()
    }

    fun setFlashMode(imageCapture: ImageCapture, mode: Int) {
        imageCapture.flashMode = mode
    }

    fun setTorchEnabled(session: CameraSession, enabled: Boolean) {
        session.camera.cameraControl.enableTorch(enabled)
    }

    fun restoreDefaultFocus(session: CameraSession) {
        CameraDeviceSupport.applyDefaultFocus(
            camera = session.camera,
            strategy = session.defaultFocusStrategy,
            qualityHints = session.qualityHints,
        )
    }

    fun focusAt(
        previewView: PreviewView,
        session: CameraSession,
        x: Float,
        y: Float,
        executor: Executor,
    ) {
        CameraDeviceSupport.clearCamera2FocusOverrides(
            camera = session.camera,
            qualityHints = session.qualityHints,
            focusStrategy = session.defaultFocusStrategy,
        )

        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point)
            .setAutoCancelDuration(1_500, TimeUnit.MILLISECONDS)
            .build()
        session.camera.cameraControl.startFocusAndMetering(action)
            .addListener(
                { restoreDefaultFocus(session) },
                executor,
            )
    }

    private fun resolveBackCameraSelector(provider: ProcessCameraProvider): CameraSelector {
        if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
            return CameraSelector.DEFAULT_BACK_CAMERA
        }
        val back = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .build()
        if (provider.hasCamera(back)) {
            return back
        }
        throw IllegalStateException("На устройстве нет задней камеры")
    }

    suspend fun captureToJpegBytes(
        imageCapture: ImageCapture,
        executor: Executor,
    ): ByteArray = suspendCancellableCoroutine { cont ->
        imageCapture.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        if (bytes.isEmpty()) {
                            cont.resumeWithException(IllegalStateException("Пустой снимок"))
                        } else {
                            cont.resume(bytes)
                        }
                    } catch (ex: Exception) {
                        cont.resumeWithException(ex)
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    cont.resumeWithException(exception)
                }
            },
        )
    }

    private suspend fun Context.getCameraProvider(): ProcessCameraProvider =
        suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(this)
            future.addListener(
                {
                    cont.resume(future.get())
                },
                ContextCompat.getMainExecutor(this),
            )
        }
}
