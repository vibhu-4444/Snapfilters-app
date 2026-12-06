package com.snapfilters.feature.camera.ui

import android.net.Uri
import android.util.Log
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.snapfilters.feature.camera.core.CameraCapabilityProber
import com.snapfilters.feature.camera.model.CameraAspectRatio
import com.snapfilters.feature.camera.model.CaptureResult
import com.snapfilters.feature.camera.model.FlashMode
import com.snapfilters.feature.camera.model.LensFacing
import java.io.File

/**
 * CameraRoute published by feature-camera per PRD v3.0 Chapter 5 & 10.
 * Directly binds the hardware CameraX lifecycle, capability prober, viewfinder surface, and shutter actions.
 */
@Composable
fun CameraRoute(
    onNavigateToEditor: (CaptureResult) -> Unit,
    onNavigateToLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToSettings: () -> Unit = {},
    viewModel: CameraViewModel? = null
) {
    val context = LocalContext.current
    val resolvedViewModel: CameraViewModel = viewModel ?: viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CameraViewModel(
                    capabilityProber = CameraCapabilityProber(context.applicationContext)
                ) as T
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by resolvedViewModel.uiState.collectAsState()

    var previewViewInstance by remember { mutableStateOf<PreviewView?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }

    // Synchronize and rebind CameraX when lens, preview surface, or aspect ratio changes
    LaunchedEffect(previewViewInstance, uiState.settings.lensFacing, uiState.settings.aspectRatio) {
        val pv = previewViewInstance ?: return@LaunchedEffect
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()

                val preferredFacing = if (uiState.settings.lensFacing == LensFacing.Front) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val cameraSelector = when {
                    cameraProvider.hasCamera(preferredFacing) -> preferredFacing
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> CameraSelector.DEFAULT_BACK_CAMERA
                }

                val targetRatio = when (uiState.settings.aspectRatio) {
                    CameraAspectRatio.Ratio16_9 -> AspectRatio.RATIO_16_9
                    else -> AspectRatio.RATIO_4_3
                }

                @Suppress("DEPRECATION")
                val previewUseCase = Preview.Builder()
                    .setTargetAspectRatio(targetRatio)
                    .build()
                    .also {
                        it.setSurfaceProvider(pv.surfaceProvider)
                    }

                @Suppress("DEPRECATION")
                val imageCapture = ImageCapture.Builder()
                    .setTargetAspectRatio(targetRatio)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setFlashMode(
                        when (uiState.settings.flashMode) {
                            FlashMode.On -> ImageCapture.FLASH_MODE_ON
                            FlashMode.Auto -> ImageCapture.FLASH_MODE_AUTO
                            FlashMode.Torch, FlashMode.Off -> ImageCapture.FLASH_MODE_OFF
                        }
                    )
                    .build()
                imageCaptureUseCase = imageCapture

                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    previewUseCase,
                    imageCapture
                )
                activeCamera = camera

                camera.cameraControl.setZoomRatio(
                    uiState.settings.zoomRatio.coerceIn(
                        uiState.capabilities.minZoomRatio,
                        uiState.capabilities.maxZoomRatio
                    )
                )
                if (uiState.capabilities.supportsExposureCompensation) {
                    camera.cameraControl.setExposureCompensationIndex(
                        uiState.settings.exposureCompensationIndex
                    )
                }
            } catch (e: Exception) {
                Log.e("SnapfiltersCamera", "Failed to bind CameraX use cases", e)
            }
        }, mainExecutor)
    }

    // Sync zoom adjustments in real-time
    LaunchedEffect(uiState.settings.zoomRatio) {
        try {
            activeCamera?.cameraControl?.setZoomRatio(uiState.settings.zoomRatio)
        } catch (e: Exception) {
            Log.e("SnapfiltersCamera", "Zoom adjustment failed", e)
        }
    }

    // Sync exposure adjustments in real-time
    LaunchedEffect(uiState.settings.exposureCompensationIndex) {
        try {
            if (uiState.capabilities.supportsExposureCompensation) {
                activeCamera?.cameraControl?.setExposureCompensationIndex(uiState.settings.exposureCompensationIndex)
            }
        } catch (e: Exception) {
            Log.e("SnapfiltersCamera", "Exposure adjustment failed", e)
        }
    }

    // Sync flash mode
    LaunchedEffect(uiState.settings.flashMode) {
        try {
            imageCaptureUseCase?.flashMode = when (uiState.settings.flashMode) {
                FlashMode.On -> ImageCapture.FLASH_MODE_ON
                FlashMode.Auto -> ImageCapture.FLASH_MODE_AUTO
                FlashMode.Torch -> {
                    activeCamera?.cameraControl?.enableTorch(true)
                    ImageCapture.FLASH_MODE_OFF
                }
                FlashMode.Off -> {
                    activeCamera?.cameraControl?.enableTorch(false)
                    ImageCapture.FLASH_MODE_OFF
                }
            }
        } catch (e: Exception) {
            Log.e("SnapfiltersCamera", "Flash mode adjustment failed", e)
        }
    }

    // Handle Tap-to-Focus and persistent AE/AF Lock
    LaunchedEffect(uiState.focusSequence, uiState.settings.isFocusLocked) {
        val pv = previewViewInstance ?: return@LaunchedEffect
        val cam = activeCamera ?: return@LaunchedEffect
        try {
            val focus = uiState.focusPoint
            if (focus == null && !uiState.settings.isFocusLocked) {
                cam.cameraControl.cancelFocusAndMetering()
                return@LaunchedEffect
            }
            val targetPoint = focus ?: Pair(0.5f, 0.5f)
            if (pv.width > 0 && pv.height > 0) {
                val factory = pv.meteringPointFactory
                val point = factory.createPoint(targetPoint.first * pv.width, targetPoint.second * pv.height)
                val builder = FocusMeteringAction.Builder(point)
                if (uiState.settings.isFocusLocked) {
                    builder.disableAutoCancel()
                }
                cam.cameraControl.startFocusAndMetering(builder.build())
            }
        } catch (e: Exception) {
            Log.e("SnapfiltersCamera", "Focus metering failed", e)
        }
    }

    // Handle photo capture events
    LaunchedEffect(Unit) {
        resolvedViewModel.events.collect { event ->
            when (event) {
                is CameraUiEvent.TriggerCapture -> {
                    val captureUseCase = imageCaptureUseCase
                    if (captureUseCase == null) {
                        resolvedViewModel.onCaptureCompleted()
                        return@collect
                    }
                    val photoFile = File(
                        context.cacheDir,
                        "SNAP_${System.currentTimeMillis()}.jpg"
                    )
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                    val mainExecutor = ContextCompat.getMainExecutor(context)

                    captureUseCase.takePicture(
                        outputOptions,
                        mainExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                val uri = output.savedUri ?: Uri.fromFile(photoFile)
                                resolvedViewModel.onCaptureCompleted()
                                onNavigateToEditor(
                                    CaptureResult(
                                        uri = uri,
                                        width = 0,
                                        height = 0,
                                        orientation = 0,
                                        filterId = event.filterId,
                                        intensity = event.intensity
                                    )
                                )
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Log.e("SnapfiltersCamera", "Photo capture failed", exception)
                                resolvedViewModel.onCaptureCompleted()
                            }
                        }
                    )
                }
                else -> Unit
            }
        }
    }

    CameraScreen(
        viewModel = resolvedViewModel,
        onPreviewViewReady = { pv ->
            previewViewInstance = pv
        },
        onNavigateToLibrary = onNavigateToLibrary,
        onNavigateToSettings = onNavigateToSettings,
        modifier = modifier
    )
}
