package com.timeshtamp.feature.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material3.IconButton
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.input.pointer.pointerInput
import com.timeshtamp.core.ui.TimeshtampColors
import com.timeshtamp.core.ui.TimeshtampDimens
import com.timeshtamp.feature.camera.ui.FocusIndicator
import com.timeshtamp.core.ui.components.DateTimeFieldStyle
import com.timeshtamp.core.ui.components.DateTimeStampField
import com.timeshtamp.feature.camera.ui.CameraStampOverlay
import com.timeshtamp.feature.camera.ui.DateWheelSheet
import com.timeshtamp.feature.camera.ui.TimeWheelSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun requiredPermissions(): Array<String> = arrayOf(Manifest.permission.CAMERA)

private fun Context.hasAllPermissions(): Boolean =
    requiredPermissions().all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CameraScreen(
    viewModel: CameraViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var cameraSession by remember { mutableStateOf<CameraSession?>(null) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var hasPermissions by remember { mutableStateOf(context.hasAllPermissions()) }
    val executor = remember { ContextCompat.getMainExecutor(context) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
            // COMPATIBLE (TextureView) — шире поддержка OEM, чем SurfaceView/PERFORMANCE.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    fun refreshPermissions() {
        hasPermissions = context.hasAllPermissions()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        refreshPermissions()
        if (result.values.all { it }) {
            viewModel.setCameraReady(false)
            cameraSession = null
        } else {
            scope.launch {
                snackbar.showSnackbar("Нужно разрешение камеры")
            }
        }
    }

    LaunchedEffect(uiState.flashState, cameraSession) {
        val session = cameraSession ?: return@LaunchedEffect
        val flash = uiState.flashState
        if (flash.torchOn) {
            runCatching {
                CameraController.setTorchEnabled(session, true)
                CameraController.setFlashMode(session.imageCapture, ImageCapture.FLASH_MODE_OFF)
            }.onFailure { ex ->
                snackbar.showSnackbar(ex.message ?: "Фонарик недоступен")
            }
        } else {
            runCatching { CameraController.setTorchEnabled(session, false) }
            val mode = when (flash.captureMode) {
                CaptureFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
                CaptureFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                CaptureFlashMode.ON -> ImageCapture.FLASH_MODE_ON
            }
            runCatching { CameraController.setFlashMode(session.imageCapture, mode) }
                .onFailure { ex -> snackbar.showSnackbar(ex.message ?: "Вспышка недоступна") }
        }
    }

    LaunchedEffect(uiState.focusVisible, cameraSession) {
        if (!uiState.focusVisible) {
            cameraSession?.let { session ->
                runCatching { CameraController.restoreDefaultFocus(session) }
            }
        }
    }

    LaunchedEffect(uiState.focusVisible, uiState.focusPoint) {
        if (uiState.focusVisible) {
            delay(1_500)
            viewModel.hideFocusIndicator()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermissions) {
        if (!hasPermissions) {
            permissionLauncher.launch(requiredPermissions())
        }
    }

    LaunchedEffect(hasPermissions, lifecycleOwner, previewSize) {
        if (!hasPermissions) {
            viewModel.setCameraReady(false)
            cameraSession = null
            return@LaunchedEffect
        }
        if (previewSize.width == 0 || previewSize.height == 0) {
            return@LaunchedEffect
        }
        viewModel.setCameraReady(false)
        cameraSession = null
        try {
            val session = CameraController.bindPreview(
                context = context,
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
            )
            cameraSession = session
            viewModel.setCameraReady(true)
        } catch (ex: Exception) {
            viewModel.setCameraReady(false)
            snackbar.showSnackbar(ex.message ?: "Камера недоступна")
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = TimeshtampColors.cameraScaffold,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .onSizeChanged { previewSize = it },
        ) {
            if (hasPermissions) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(uiState.isCameraReady, uiState.captureFeedback) {
                            if (!uiState.isCameraReady || uiState.captureFeedback != CaptureFeedback.Ready) return@pointerInput
                            detectTapGestures { offset ->
                                val session = cameraSession ?: return@detectTapGestures
                                runCatching {
                                    CameraController.focusAt(
                                        previewView = previewView,
                                        session = session,
                                        x = offset.x,
                                        y = offset.y,
                                        executor = executor,
                                    )
                                }.onFailure { ex ->
                                    scope.launch {
                                        snackbar.showSnackbar(ex.message ?: "Фокус недоступен")
                                    }
                                }
                                viewModel.showFocusAt(offset.x, offset.y)
                            }
                        },
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize(),
                    )
                    val focus = uiState.focusPoint
                    if (focus != null) {
                        FocusIndicator(
                            xPx = focus.first,
                            yPx = focus.second,
                            visible = uiState.focusVisible,
                        )
                    }
                }
            } else {
                PermissionPrompt(
                    onRequest = { permissionLauncher.launch(requiredPermissions()) },
                    onOpenSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                    },
                )
            }

            val session = cameraSession
            if (
                hasPermissions && uiState.isCameraReady &&
                previewSize.width > 0 && session != null
            ) {
                CameraStampOverlay(
                    text = uiState.stampText,
                    appearance = settings.appearance,
                    viewWidthPx = previewSize.width.toFloat(),
                    viewHeightPx = previewSize.height.toFloat(),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (hasPermissions && uiState.isCameraReady && cameraSession?.cameraInfo?.hasFlashUnit() == true) {
                val flash = uiState.flashState
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(TimeshtampDimens.chipSpacing)
                        .combinedClickable(
                            onClick = { viewModel.cycleFlashMode() },
                            onLongClick = { viewModel.toggleTorch() },
                        )
                        .padding(TimeshtampDimens.chipSpacing),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            flash.torchOn -> Icons.Outlined.FlashOn
                            flash.captureMode == CaptureFlashMode.AUTO -> Icons.Outlined.FlashAuto
                            flash.captureMode == CaptureFlashMode.ON -> Icons.Outlined.FlashOn
                            else -> Icons.Outlined.FlashOff
                        },
                        contentDescription = "Вспышка",
                        tint = TimeshtampColors.onMediaSurface,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(TimeshtampDimens.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing),
            ) {
                DateTimeStampField(
                    stampText = uiState.stampText,
                    onDateClick = viewModel::openDateSheet,
                    onTimeClick = viewModel::openTimeSheet,
                    style = DateTimeFieldStyle.CameraOverlay,
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        !hasPermissions -> {
                            Text(
                                "Разрешите камеру для съёмки",
                                color = TimeshtampColors.onMediaSurface.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                            )
                        }
                        !uiState.isCameraReady -> {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                        else -> {
                            val feedback = uiState.captureFeedback
                            val isBusy = feedback != CaptureFeedback.Ready
                            LargeFloatingActionButton(
                                onClick = {
                                    if (isBusy) return@LargeFloatingActionButton
                                    val capture = cameraSession?.imageCapture
                                    if (capture == null) {
                                        scope.launch {
                                            snackbar.showSnackbar("Камера ещё не готова")
                                        }
                                        return@LargeFloatingActionButton
                                    }
                                    scope.launch {
                                        try {
                                            val bytes = CameraController.captureToJpegBytes(capture, executor)
                                            viewModel.capture(bytes)
                                        } catch (ex: Exception) {
                                            snackbar.showSnackbar(
                                                ex.message ?: "Не удалось сделать снимок",
                                            )
                                        }
                                    }
                                },
                                shape = CircleShape,
                                containerColor = when (feedback) {
                                    CaptureFeedback.Saved -> TimeshtampColors.successCapture
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(TimeshtampDimens.fabSize),
                            ) {
                                when (feedback) {
                                    CaptureFeedback.Saving -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(TimeshtampDimens.fabProgressSize),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 3.dp,
                                        )
                                    }
                                    CaptureFeedback.Saved -> {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Сохранено",
                                            modifier = Modifier.size(TimeshtampDimens.fabIconSize),
                                        )
                                    }
                                    CaptureFeedback.Ready -> {
                                        Icon(
                                            Icons.Default.CameraAlt,
                                            contentDescription = "Снять",
                                            modifier = Modifier.size(TimeshtampDimens.fabIconSize),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showTimeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = viewModel::closeSheets, sheetState = sheetState) {
            TimeWheelSheet(
                hour = uiState.dateTime.hour,
                minute = uiState.dateTime.minute,
                second = uiState.dateTime.second,
                onConfirm = viewModel::updateTime,
            )
        }
    }

    if (uiState.showDateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = viewModel::closeSheets, sheetState = sheetState) {
            DateWheelSheet(
                day = uiState.dateTime.dayOfMonth,
                month = uiState.dateTime.monthValue,
                year = uiState.dateTime.year,
                onConfirm = viewModel::updateDate,
            )
        }
    }
}

@Composable
private fun PermissionPrompt(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(TimeshtampDimens.emptyStatePadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Для съёмки нужен доступ к камере",
            color = TimeshtampColors.onMediaSurface,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = onRequest,
            modifier = Modifier.padding(top = 20.dp),
        ) {
            Text("Разрешить")
        }
        OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text("Открыть настройки")
        }
    }
}
