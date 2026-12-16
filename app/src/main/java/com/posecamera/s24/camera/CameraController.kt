package com.posecamera.s24.camera

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Rational
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.posecamera.s24.model.AspectRatioOption
import com.posecamera.s24.model.FlashOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class CameraController(private val context: Context) {

    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        isFrontCamera: Boolean,
        aspectRatio: AspectRatioOption,
        flash: FlashOption,
        requestedZoom: Float,
        onZoomBoundsChanged: (minZoom: Float, maxZoom: Float, currentZoom: Float) -> Unit,
        onExposureBoundsChanged: (minExp: Int, maxExp: Int) -> Unit = { _, _ -> },
        onError: (Throwable) -> Unit
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                cameraProvider.unbindAll()

                val selector = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(
                        AspectRatioStrategy(
                            aspectRatio.cameraXRatio,
                            AspectRatioStrategy.FALLBACK_RULE_AUTO
                        )
                    )
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setFlashMode(flash.cameraXMode)
                    .setResolutionSelector(resolutionSelector)
                    .build()

                val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
                val viewPortRational = when (aspectRatio) {
                    AspectRatioOption.RATIO_4_3 -> Rational(3, 4)
                    AspectRatioOption.RATIO_16_9 -> Rational(9, 16)
                    AspectRatioOption.RATIO_1_1 -> Rational(1, 1)
                }
                val viewPort = ViewPort.Builder(viewPortRational, rotation).build()

                val useCaseGroup = UseCaseGroup.Builder()
                    .addUseCase(preview)
                    .addUseCase(capture)
                    .setViewPort(viewPort)
                    .build()

                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    useCaseGroup
                )

                camera = boundCamera
                imageCapture = capture

                val zoomState = boundCamera.cameraInfo.zoomState.value
                val minZ = zoomState?.minZoomRatio ?: 1f
                val maxZ = zoomState?.maxZoomRatio ?: 10f
                val clamped = requestedZoom.coerceIn(minZ, maxZ)
                boundCamera.cameraControl.setZoomRatio(clamped)
                onZoomBoundsChanged(minZ, maxZ, clamped)

                val expRange = boundCamera.cameraInfo.exposureState.exposureCompensationRange
                onExposureBoundsChanged(expRange.lower, expRange.upper)
            } catch (t: Throwable) {
                onError(t)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun unbindCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                providerFuture.get().unbindAll()
            }
            camera = null
            imageCapture = null
        }, ContextCompat.getMainExecutor(context))
    }

    fun setZoomRatio(ratio: Float): Float {
        val cam = camera ?: return ratio
        val zoomState = cam.cameraInfo.zoomState.value
        val minZ = zoomState?.minZoomRatio ?: 1f
        val maxZ = zoomState?.maxZoomRatio ?: 10f
        val clamped = ratio.coerceIn(minZ, maxZ)
        cam.cameraControl.setZoomRatio(clamped)
        return clamped
    }

    fun setFlashMode(flash: FlashOption) {
        imageCapture?.flashMode = flash.cameraXMode
    }

    fun setExposureIndex(index: Int): Int {
        val cam = camera ?: return index
        val range = cam.cameraInfo.exposureState.exposureCompensationRange
        val clamped = index.coerceIn(range.lower, range.upper)
        cam.cameraControl.setExposureCompensationIndex(clamped)
        return clamped
    }

    fun focusAtPoint(previewView: PreviewView, x: Float, y: Float) {
        val cam = camera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        )
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    fun takePhoto(
        onSaved: (Uri) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError(IllegalStateException("Camera not ready"))
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "POSE_$timestamp.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PoseCamera")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val savedUri = outputFileResults.savedUri
                    if (savedUri != null) {
                        onSaved(savedUri)
                    } else {
                        onError(IllegalStateException("Saved URI was null"))
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception)
                }
            }
        )
    }
}
