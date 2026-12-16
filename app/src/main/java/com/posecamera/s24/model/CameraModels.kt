package com.posecamera.s24.model

import android.net.Uri
import androidx.camera.core.AspectRatio
import androidx.camera.core.ImageCapture

enum class PosePreset(val label: String) {
    NONE("Off"),
    TEMPLATE("Pose"),
    CUSTOM_DRAW("Draw"),
    GHOST_IMAGE("Ghost")
}

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

enum class AspectRatioOption(val label: String, val cameraXRatio: Int, val floatRatio: Float) {
    RATIO_4_3("4:3", AspectRatio.RATIO_4_3, 3f / 4f),
    RATIO_16_9("16:9", AspectRatio.RATIO_16_9, 9f / 16f),
    RATIO_1_1("1:1", AspectRatio.RATIO_4_3, 1f)
}

enum class FlashOption(val label: String, val cameraXMode: Int) {
    OFF("Off", ImageCapture.FLASH_MODE_OFF),
    ON("On", ImageCapture.FLASH_MODE_ON),
    AUTO("Auto", ImageCapture.FLASH_MODE_AUTO)
}

enum class TimerOption(val label: String, val seconds: Int) {
    OFF("Off", 0),
    THREE("3s", 3),
    TEN("10s", 10)
}

data class OverlayTransform(
    val opacity: Float = 0.7f,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val isMirrored: Boolean = false,
    val isDarkOutline: Boolean = false
)

data class LevelState(
    val rollDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val isLevel: Boolean = false
)

data class CameraUiState(
    val isFrontCamera: Boolean = false,
    val zoomRatio: Float = 1f,
    val minZoom: Float = 0.6f,
    val maxZoom: Float = 10f,
    val exposureIndex: Int = 0,
    val minExposure: Int = -6,
    val maxExposure: Int = 6,
    val flash: FlashOption = FlashOption.OFF,
    val timer: TimerOption = TimerOption.OFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val showGrid: Boolean = true,
    val showLevel: Boolean = true,
    val activePreset: PosePreset = PosePreset.TEMPLATE,
    val selectedPack: PosePack = PosePack.EDITORIAL,
    val selectedPoseId: String = "editorial_jawline",
    val myPoses: List<PoseTemplate> = emptyList(),
    val ghostImageUri: Uri? = null,
    val customStrokes: List<List<NormalizedPoint>> = emptyList(),
    val isDrawingPose: Boolean = false,
    val overlayTransform: OverlayTransform = OverlayTransform(),
    val isOverlayEditing: Boolean = false,
    val lastCapturedUri: Uri? = null,
    val countdownRemaining: Int = 0,
    val isCapturing: Boolean = false,
    val statusMessage: String? = null
)
