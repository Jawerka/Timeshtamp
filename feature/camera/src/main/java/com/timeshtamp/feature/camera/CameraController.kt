package com.timeshtamp.feature.camera

import android.content.Context
import android.view.Surface
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

data class CameraSession(
    val imageCapture: ImageCapture,
    val camera: Camera,
    val cameraInfo: CameraInfo,
)

object CameraController {
    suspend fun bindPreview(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
    ): CameraSession {
        val provider = context.getCameraProvider()
        val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
        val preview = Preview.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .setTargetRotation(rotation)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val imageCapture = ImageCapture.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(rotation)
            .build()
        val selector = resolveBackCameraSelector(provider)
        provider.unbindAll()
        val viewPort = previewView.getViewPort(rotation)
            ?: throw IllegalStateException("PreviewView ещё не готов")
        val useCaseGroup = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(imageCapture)
            .setViewPort(viewPort)
            .build()
        val camera = provider.bindToLifecycle(lifecycleOwner, selector, useCaseGroup)
        return CameraSession(
            imageCapture = imageCapture,
            camera = camera,
            cameraInfo = camera.cameraInfo,
        )
    }

    fun setFlashMode(imageCapture: ImageCapture, mode: Int) {
        imageCapture.flashMode = mode
    }

    fun setTorchEnabled(session: CameraSession, enabled: Boolean) {
        session.camera.cameraControl.enableTorch(enabled)
    }

    fun focusAt(
        previewView: PreviewView,
        session: CameraSession,
        x: Float,
        y: Float,
    ) {
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point).build()
        session.camera.cameraControl.startFocusAndMetering(action)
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
