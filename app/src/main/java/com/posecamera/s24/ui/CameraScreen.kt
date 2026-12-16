package com.posecamera.s24.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.posecamera.s24.ai.AiConfigStore
import com.posecamera.s24.ai.AiPoseService
import com.posecamera.s24.ai.AiPoseSuggestion
import com.posecamera.s24.camera.CameraController
import com.posecamera.s24.model.AspectRatioOption
import com.posecamera.s24.model.CameraUiState
import com.posecamera.s24.model.FlashOption
import com.posecamera.s24.model.OverlayTransform
import com.posecamera.s24.model.PoseCatalog
import com.posecamera.s24.model.PosePack
import com.posecamera.s24.model.PosePreset
import com.posecamera.s24.model.PoseTemplate
import com.posecamera.s24.model.TimerOption
import com.posecamera.s24.sensor.rememberLevelState
import com.posecamera.s24.storage.CustomPoseStore
import com.posecamera.s24.storage.MyPosesStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val IDLE_TIMEOUT_MS = 180_000L
private const val IDLE_WARNING_WINDOW_MS = 30_000L

@Composable
fun CameraScreen(remoteShutterTrigger: Int = 0) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        PermissionGate(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            }
        )
        return
    }

    var uiState by remember { mutableStateOf(CameraUiState()) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var showPoseLibrary by remember { mutableStateOf(false) }
    var showAiSettings by remember { mutableStateOf(false) }
    var showAiSuggestions by remember { mutableStateOf(false) }
    var isAiLoading by remember { mutableStateOf(false) }
    var aiSuggestions by remember { mutableStateOf<List<AiPoseSuggestion>>(emptyList()) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var aiConfig by remember(context) { mutableStateOf(AiConfigStore.load(context)) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var evTick by remember { mutableStateOf(0) }
    var showEvSlider by remember { mutableStateOf(false) }
    var lockedBgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extractSourceUri by remember { mutableStateOf<Uri?>(null) }
    var lastActivityMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var isCameraSleeping by remember { mutableStateOf(false) }
    var idleWarningSeconds by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        val savedStrokes = CustomPoseStore.loadStrokes(context)
        val savedMyPoses = MyPosesStore.loadMyPoses(context)
        uiState = uiState.copy(
            customStrokes = if (savedStrokes.isNotEmpty()) savedStrokes else uiState.customStrokes,
            myPoses = savedMyPoses
        )
    }

    LaunchedEffect(focusPoint, evTick) {
        if (focusPoint != null || evTick > 0) {
            if (focusPoint != null) {
                showEvSlider = true
                delay(1200L)
                focusPoint = null
                delay(1800L)
            } else {
                delay(2800L)
            }
            showEvSlider = false
        }
    }

    val cameraController = remember(context) { CameraController(context) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val levelState by rememberLevelState(enabled = uiState.showLevel)

    val pickGhostImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uiState = uiState.copy(
                ghostImageUri = uri,
                activePreset = PosePreset.GHOST_IMAGE,
                overlayTransform = OverlayTransform()
            )
        }
    }

    val pickExtractImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            extractSourceUri = uri
        }
    }

    // Re-bind or unbind CameraX whenever lens, aspect ratio, or sleep state changes
    LaunchedEffect(uiState.isFrontCamera, uiState.aspectRatio, isCameraSleeping) {
        if (isCameraSleeping) {
            cameraController.unbindCamera()
        } else {
            cameraController.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                isFrontCamera = uiState.isFrontCamera,
                aspectRatio = uiState.aspectRatio,
                flash = uiState.flash,
                requestedZoom = if (uiState.isFrontCamera) 1f else uiState.zoomRatio,
                onZoomBoundsChanged = { minZ, maxZ, currentZ ->
                    uiState = uiState.copy(
                        minZoom = minZ,
                        maxZoom = maxZ,
                        zoomRatio = currentZ
                    )
                },
                onExposureBoundsChanged = { minE, maxE ->
                    uiState = uiState.copy(
                        minExposure = minE,
                        maxExposure = maxE,
                        exposureIndex = 0
                    )
                },
                onError = { err ->
                    uiState = uiState.copy(statusMessage = err.localizedMessage ?: "Camera error")
                }
            )
        }
    }

    // Monitor inactivity and turn off camera after IDLE_TIMEOUT_MS
    LaunchedEffect(isCameraSleeping, uiState.countdownRemaining) {
        if (isCameraSleeping) return@LaunchedEffect
        while (true) {
            delay(1000L)
            if (uiState.countdownRemaining > 0) {
                lastActivityMs = System.currentTimeMillis()
                idleWarningSeconds = 0
                continue
            }
            val elapsed = System.currentTimeMillis() - lastActivityMs
            when {
                elapsed >= IDLE_TIMEOUT_MS -> {
                    idleWarningSeconds = 0
                    isCameraSleeping = true
                    break
                }

                elapsed >= IDLE_TIMEOUT_MS - IDLE_WARNING_WINDOW_MS -> {
                    idleWarningSeconds = ((IDLE_TIMEOUT_MS - elapsed) / 1000L).toInt().coerceAtLeast(1)
                }

                else -> {
                    idleWarningSeconds = 0
                }
            }
        }
    }

    fun triggerCapture() {
        if (uiState.isCapturing || uiState.countdownRemaining > 0) return

        scope.launch {
            val seconds = uiState.timer.seconds
            if (seconds > 0) {
                for (t in seconds downTo 1) {
                    uiState = uiState.copy(countdownRemaining = t)
                    delay(1000L)
                }
                uiState = uiState.copy(countdownRemaining = 0)
            }

            uiState = uiState.copy(isCapturing = true)
            showShutterFlash = true
            cameraController.takePhoto(
                onSaved = { uri ->
                    uiState = uiState.copy(
                        isCapturing = false,
                        lastCapturedUri = uri,
                        statusMessage = null
                    )
                },
                onError = { err ->
                    uiState = uiState.copy(
                        isCapturing = false,
                        statusMessage = err.localizedMessage ?: "Capture failed"
                    )
                }
            )
            delay(140L)
            showShutterFlash = false
        }
    }

    LaunchedEffect(remoteShutterTrigger) {
        if (remoteShutterTrigger > 0) {
            lastActivityMs = System.currentTimeMillis()
            idleWarningSeconds = 0
            if (isCameraSleeping) {
                isCameraSleeping = false
            } else {
                triggerCapture()
            }
        }
    }

    fun runAiAnalysis() {
        val currentConfig = aiConfig
        if (currentConfig.apiKey.isBlank() || currentConfig.baseUrl.isBlank() || currentConfig.model.isBlank()) {
            showAiSettings = true
            return
        }
        val frame = previewView.bitmap
        if (frame == null) {
            aiError = "Camera frame not ready yet. Please try again."
            showAiSuggestions = true
            return
        }

        showAiSuggestions = true
        isAiLoading = true
        aiError = null
        scope.launch {
            val result = AiPoseService.suggestPoses(currentConfig, frame)
            isAiLoading = false
            result.onSuccess { suggestions ->
                aiSuggestions = suggestions
                aiError = null
            }.onFailure { err ->
                aiError = err.localizedMessage ?: "AI request failed"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            lastActivityMs = System.currentTimeMillis()
                            idleWarningSeconds = 0
                            if (isCameraSleeping) {
                                isCameraSleeping = false
                            }
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        // Top Camera Bar
        TopControlsBar(
            flash = uiState.flash,
            timer = uiState.timer,
            aspectRatio = uiState.aspectRatio,
            showGrid = uiState.showGrid,
            showLevel = uiState.showLevel,
            isBgLocked = lockedBgBitmap != null,
            onFlashToggle = {
                val next = when (uiState.flash) {
                    FlashOption.OFF -> FlashOption.ON
                    FlashOption.ON -> FlashOption.AUTO
                    FlashOption.AUTO -> FlashOption.OFF
                }
                cameraController.setFlashMode(next)
                uiState = uiState.copy(flash = next)
            },
            onTimerToggle = {
                val next = when (uiState.timer) {
                    TimerOption.OFF -> TimerOption.THREE
                    TimerOption.THREE -> TimerOption.TEN
                    TimerOption.TEN -> TimerOption.OFF
                }
                uiState = uiState.copy(timer = next)
            },
            onAspectToggle = {
                val next = when (uiState.aspectRatio) {
                    AspectRatioOption.RATIO_4_3 -> AspectRatioOption.RATIO_16_9
                    AspectRatioOption.RATIO_16_9 -> AspectRatioOption.RATIO_1_1
                    AspectRatioOption.RATIO_1_1 -> AspectRatioOption.RATIO_4_3
                }
                uiState = uiState.copy(aspectRatio = next)
            },
            onGridToggle = { uiState = uiState.copy(showGrid = !uiState.showGrid) },
            onLevelToggle = { uiState = uiState.copy(showLevel = !uiState.showLevel) },
            onToggleLockBg = {
                lockedBgBitmap = if (lockedBgBitmap != null) {
                    null
                } else {
                    previewView.bitmap
                }
            }
        )

        // Viewfinder + Overlay Stack
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val cameraGestureModifier = if (!uiState.isOverlayEditing && !uiState.isDrawingPose) {
                Modifier
                    .pointerInput(uiState.isFrontCamera, uiState.aspectRatio) {
                        detectTapGestures { tapOffset ->
                            cameraController.focusAtPoint(previewView, tapOffset.x, tapOffset.y)
                            focusPoint = tapOffset
                        }
                    }
                    .pointerInput(uiState.isFrontCamera, uiState.minZoom, uiState.maxZoom) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                val applied = cameraController.setZoomRatio(uiState.zoomRatio * zoom)
                                uiState = uiState.copy(zoomRatio = applied)
                            }
                        }
                    }
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(uiState.aspectRatio.floatRatio)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black)
                    .then(cameraGestureModifier)
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                PoseOverlayCanvas(
                    preset = uiState.activePreset,
                    selectedPoseId = uiState.selectedPoseId,
                    customPoses = uiState.myPoses,
                    ghostImageUri = uiState.ghostImageUri,
                    lockedBgBitmap = lockedBgBitmap,
                    customStrokes = uiState.customStrokes,
                    transform = uiState.overlayTransform,
                    isEditingOverlay = uiState.isOverlayEditing,
                    isDrawingPose = uiState.isDrawingPose,
                    showGrid = uiState.showGrid,
                    showLevel = uiState.showLevel,
                    levelState = levelState,
                    onTransformChange = { updated ->
                        uiState = uiState.copy(overlayTransform = updated)
                    },
                    onAddStroke = { newStroke ->
                        val updated = uiState.customStrokes + listOf(newStroke)
                        uiState = uiState.copy(customStrokes = updated)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Tap-to-focus ring indicator
                focusPoint?.let { pt ->
                    val ringHalfPx = with(LocalDensity.current) { 30.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pt.x - ringHalfPx).roundToInt(),
                                    (pt.y - ringHalfPx).roundToInt()
                                )
                            }
                            .size(60.dp)
                            .border(2.dp, Color(0xFFFACC15), CircleShape)
                    )
                }

                // Countdown overlay
                if (uiState.countdownRemaining > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.countdownRemaining.toString(),
                            color = Color.White,
                            fontSize = 72.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Shutter flash animation
                androidx.compose.animation.AnimatedVisibility(
                    visible = showShutterFlash,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.65f))
                    )
                }
            }

            // Pre-sleep warning banner at top of viewfinder
            if (idleWarningSeconds > 0 && !isCameraSleeping) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xD978350F))
                        .border(1.dp, Color(0xFFFBBF24), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Camera turning off in ${idleWarningSeconds}s · Tap anywhere",
                        color = Color(0xFFFEF3C7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else if (lockedBgBitmap != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(18.dp))
                        .clickable { lockedBgBitmap = null }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "BG Locked · Stranger Mode (Tap to unlock)",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // EV Brightness slider shown on tap-to-focus
            if (showEvSlider && uiState.maxExposure > uiState.minExposure) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 52.dp, end = 12.dp)
                        .width(170.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.WbSunny,
                        contentDescription = "Exposure",
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(16.dp)
                    )
                    Slider(
                        value = uiState.exposureIndex.toFloat(),
                        onValueChange = { raw ->
                            val idx = raw.roundToInt()
                            val applied = cameraController.setExposureIndex(idx)
                            uiState = uiState.copy(exposureIndex = applied)
                            evTick++
                        },
                        valueRange = uiState.minExposure.toFloat()..uiState.maxExposure.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFACC15),
                            activeTrackColor = Color(0xFFFACC15),
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .padding(start = 4.dp)
                    )
                }
            }

            // Lens / Zoom Pills + Zoom Slider (S24 Ultra 0.6x / 1x / 3x / 5x+)
            if (!uiState.isFrontCamera) {
                ZoomControlsOverlay(
                    currentZoom = uiState.zoomRatio,
                    minZoom = uiState.minZoom,
                    maxZoom = uiState.maxZoom,
                    onSelectZoom = { target ->
                        val applied = cameraController.setZoomRatio(target)
                        uiState = uiState.copy(zoomRatio = applied)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Fixed-height overlay adjustment slot so viewfinder size never shifts
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.isDrawingPose -> {
                    DrawControlsStrip(
                        canUndo = uiState.customStrokes.isNotEmpty(),
                        onUndo = {
                            if (uiState.customStrokes.isNotEmpty()) {
                                uiState = uiState.copy(customStrokes = uiState.customStrokes.dropLast(1))
                            }
                        },
                        onClear = {
                            uiState = uiState.copy(customStrokes = emptyList())
                        },
                        onDone = {
                            CustomPoseStore.saveStrokes(context, uiState.customStrokes)
                            uiState = uiState.copy(
                                isDrawingPose = false,
                                activePreset = if (uiState.customStrokes.isNotEmpty()) {
                                    PosePreset.CUSTOM_DRAW
                                } else {
                                    PosePreset.NONE
                                }
                            )
                        }
                    )
                }

                uiState.activePreset != PosePreset.NONE -> {
                    OverlayControlsStrip(
                        transform = uiState.overlayTransform,
                        isEditingOverlay = uiState.isOverlayEditing,
                        isCustomDraw = uiState.activePreset == PosePreset.CUSTOM_DRAW,
                        onOpacityChange = { op ->
                            uiState = uiState.copy(
                                overlayTransform = uiState.overlayTransform.copy(opacity = op)
                            )
                        },
                        onToggleDarkOutline = {
                            uiState = uiState.copy(
                                overlayTransform = uiState.overlayTransform.copy(
                                    isDarkOutline = !uiState.overlayTransform.isDarkOutline
                                )
                            )
                        },
                        onToggleEditOverlay = {
                            uiState = uiState.copy(isOverlayEditing = !uiState.isOverlayEditing)
                        },
                        onRedrawPose = {
                            uiState = uiState.copy(
                                isDrawingPose = true,
                                isOverlayEditing = false
                            )
                        },
                        onMirrorToggle = {
                            uiState = uiState.copy(
                                overlayTransform = uiState.overlayTransform.copy(
                                    isMirrored = !uiState.overlayTransform.isMirrored
                                )
                            )
                        },
                        onResetTransform = {
                            uiState = uiState.copy(overlayTransform = OverlayTransform())
                        },
                        onExtractPoseFromPhoto = {
                            pickExtractImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickGhostImage = {
                            pickGhostImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }

                else -> {
                    Text(
                        text = "Overlay off · Tap viewfinder to focus",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Pose Presets Strip
        PosePresetRow(
            activePreset = uiState.activePreset,
            selectedPack = uiState.selectedPack,
            selectedPoseId = uiState.selectedPoseId,
            myPoses = uiState.myPoses,
            hasGhostImage = uiState.ghostImageUri != null,
            onOpenPacks = { showPoseLibrary = true },
            onOpenAi = { runAiAnalysis() },
            onSelectTemplate = { pose ->
                uiState = uiState.copy(
                    activePreset = PosePreset.TEMPLATE,
                    selectedPack = pose.pack,
                    selectedPoseId = pose.id,
                    isDrawingPose = false
                )
            },
            onSelectPreset = { preset ->
                when {
                    preset == PosePreset.GHOST_IMAGE && uiState.ghostImageUri == null -> {
                        pickGhostImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }

                    preset == PosePreset.CUSTOM_DRAW -> {
                        uiState = uiState.copy(
                            activePreset = PosePreset.CUSTOM_DRAW,
                            isDrawingPose = uiState.customStrokes.isEmpty(),
                            isOverlayEditing = false
                        )
                    }

                    else -> {
                        uiState = uiState.copy(
                            activePreset = preset,
                            isDrawingPose = false
                        )
                    }
                }
            }
        )

        // Bottom Shutter Bar
        BottomShutterBar(
            lastCapturedUri = uiState.lastCapturedUri,
            isCapturing = uiState.isCapturing || uiState.countdownRemaining > 0,
            onThumbnailClick = {
                if (uiState.lastCapturedUri != null) {
                    showPreviewDialog = true
                }
            },
            onShutterClick = { triggerCapture() },
            onSwitchCamera = {
                uiState = uiState.copy(
                    isFrontCamera = !uiState.isFrontCamera,
                    zoomRatio = 1f
                )
            }
        )

        uiState.statusMessage?.let { msg ->
            Text(
                text = msg,
                color = Color(0xFFF87171),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 4.dp)
            )
        }
        }

        // Camera sleep popup overlay when inactive for 3 min
        if (isCameraSleeping) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.84f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0F172A))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.VideocamOff,
                        contentDescription = "Camera paused",
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Camera Turned Off",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Paused after 3 min of inactivity to save battery and prevent overheating.",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            lastActivityMs = System.currentTimeMillis()
                            idleWarningSeconds = 0
                            isCameraSleeping = false
                        }
                    ) {
                        Text("Resume Camera", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val previewUri = uiState.lastCapturedUri
    if (showPreviewDialog && previewUri != null) {
        PhotoPreviewDialog(
            photoUri = previewUri,
            onDismiss = { showPreviewDialog = false },
            onDelete = {
                showPreviewDialog = false
                uiState = uiState.copy(lastCapturedUri = null)
            }
        )
    }

    if (showPoseLibrary) {
        PoseLibrarySheet(
            currentPack = uiState.selectedPack,
            selectedPoseId = uiState.selectedPoseId,
            myPoses = uiState.myPoses,
            onSelectPose = { pose ->
                showPoseLibrary = false
                uiState = uiState.copy(
                    activePreset = PosePreset.TEMPLATE,
                    selectedPack = pose.pack,
                    selectedPoseId = pose.id,
                    isDrawingPose = false,
                    isOverlayEditing = false,
                    overlayTransform = OverlayTransform(
                        opacity = uiState.overlayTransform.opacity,
                        isDarkOutline = uiState.overlayTransform.isDarkOutline
                    )
                )
            },
            onImportExtractPose = {
                showPoseLibrary = false
                pickExtractImageLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDeleteMyPose = { id ->
                val remaining = MyPosesStore.deletePose(context, id)
                uiState = uiState.copy(
                    myPoses = remaining,
                    selectedPoseId = if (uiState.selectedPoseId == id) {
                        remaining.firstOrNull()?.id ?: "editorial_jawline"
                    } else {
                        uiState.selectedPoseId
                    },
                    selectedPack = if (uiState.selectedPoseId == id && remaining.isEmpty()) {
                        PosePack.EDITORIAL
                    } else {
                        uiState.selectedPack
                    }
                )
            },
            onDismiss = { showPoseLibrary = false }
        )
    }

    val pendingExtractUri = extractSourceUri
    if (pendingExtractUri != null) {
        ExtractPoseDialog(
            sourceUri = pendingExtractUri,
            defaultName = "My Pose #${uiState.myPoses.size + 1}",
            onSaved = { savedPose ->
                extractSourceUri = null
                uiState = uiState.copy(
                    myPoses = listOf(savedPose) + uiState.myPoses,
                    activePreset = PosePreset.TEMPLATE,
                    selectedPack = PosePack.MY_POSES,
                    selectedPoseId = savedPose.id,
                    isDrawingPose = false,
                    isOverlayEditing = false
                )
            },
            onDismiss = { extractSourceUri = null }
        )
    }

    if (showAiSuggestions) {
        AiSuggestionsSheet(
            isLoading = isAiLoading,
            suggestions = aiSuggestions,
            errorMessage = aiError,
            onSelectSuggestion = { suggestion ->
                showAiSuggestions = false
                val targetPack = PoseCatalog.byId(suggestion.poseId)?.pack ?: uiState.selectedPack
                uiState = uiState.copy(
                    activePreset = PosePreset.TEMPLATE,
                    selectedPack = targetPack,
                    selectedPoseId = suggestion.poseId,
                    isDrawingPose = false,
                    isOverlayEditing = false,
                    overlayTransform = OverlayTransform(opacity = uiState.overlayTransform.opacity)
                )
            },
            onRetry = { runAiAnalysis() },
            onOpenSettings = { showAiSettings = true },
            onDismiss = { showAiSuggestions = false }
        )
    }

    if (showAiSettings) {
        AiSettingsDialog(
            initialConfig = aiConfig,
            onSave = { updated ->
                AiConfigStore.save(context, updated)
                aiConfig = updated
                showAiSettings = false
                if (updated.apiKey.isNotBlank()) {
                    runAiAnalysis()
                }
            },
            onDismiss = { showAiSettings = false }
        )
    }
}

@Composable
private fun TopControlsBar(
    flash: FlashOption,
    timer: TimerOption,
    aspectRatio: AspectRatioOption,
    showGrid: Boolean,
    showLevel: Boolean,
    isBgLocked: Boolean,
    onFlashToggle: () -> Unit,
    onTimerToggle: () -> Unit,
    onAspectToggle: () -> Unit,
    onGridToggle: () -> Unit,
    onLevelToggle: () -> Unit,
    onToggleLockBg: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onFlashToggle) {
            val icon = when (flash) {
                FlashOption.OFF -> Icons.Default.FlashOff
                FlashOption.ON -> Icons.Default.FlashOn
                FlashOption.AUTO -> Icons.Default.FlashAuto
            }
            val tint = if (flash == FlashOption.OFF) Color.White else Color(0xFFFACC15)
            Icon(icon, contentDescription = "Flash ${flash.label}", tint = tint)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onTimerToggle)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = "Timer",
                tint = if (timer == TimerOption.OFF) Color.White else Color(0xFF38BDF8),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = timer.label,
                color = if (timer == TimerOption.OFF) Color.White else Color(0xFF38BDF8),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .clickable(onClick = onAspectToggle)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = aspectRatio.label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        IconButton(onClick = onGridToggle) {
            Icon(
                if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                contentDescription = "Grid",
                tint = if (showGrid) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.6f)
            )
        }

        IconButton(onClick = onLevelToggle) {
            Icon(
                Icons.Default.ScreenRotation,
                contentDescription = "Level",
                tint = if (showLevel) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.6f)
            )
        }

        IconButton(onClick = onToggleLockBg) {
            Icon(
                Icons.Default.Wallpaper,
                contentDescription = "Lock Background",
                tint = if (isBgLocked) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun ZoomControlsOverlay(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val sliderMax = maxZoom.coerceAtMost(15f).coerceAtLeast(minZoom + 0.1f)
    val stops = listOf(0.6f, 1f, 3f, 5f).filter { it in (minZoom - 0.05f)..maxZoom }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (stops.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stops.forEach { stop ->
                    val selected = kotlin.math.abs(currentZoom - stop) < 0.25f
                    val label = if (stop == 0.6f) "0.6x" else "${stop.toInt()}x"
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) Color(0xFFFACC15) else Color.Transparent)
                            .clickable { onSelectZoom(stop) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Smooth Zoom Slider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "%.1fx", currentZoom),
                color = Color(0xFFFACC15),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(42.dp)
            )
            Slider(
                value = currentZoom.coerceIn(minZoom, sliderMax),
                onValueChange = onSelectZoom,
                valueRange = minZoom..sliderMax,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFACC15),
                    activeTrackColor = Color(0xFFFACC15),
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
            )
        }
    }
}

@Composable
private fun DrawControlsStrip(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Draw pose (S Pen / finger)",
            color = Color(0xFFFACC15),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo stroke",
                    tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.35f)
                )
            }
            IconButton(onClick = onClear, enabled = canUndo, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Clear drawing",
                    tint = if (canUndo) Color(0xFFF87171) else Color.White.copy(alpha = 0.35f)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF4ADE80))
                    .clickable(onClick = onDone)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Done drawing",
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Done", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OverlayControlsStrip(
    transform: OverlayTransform,
    isEditingOverlay: Boolean,
    isCustomDraw: Boolean,
    onOpacityChange: (Float) -> Unit,
    onToggleDarkOutline: () -> Unit,
    onToggleEditOverlay: () -> Unit,
    onRedrawPose: () -> Unit,
    onMirrorToggle: () -> Unit,
    onResetTransform: () -> Unit,
    onExtractPoseFromPhoto: () -> Unit,
    onPickGhostImage: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Opacity", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
        Slider(
            value = transform.opacity,
            onValueChange = onOpacityChange,
            valueRange = 0.15f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8)
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        )
        if (isCustomDraw) {
            IconButton(onClick = onRedrawPose, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Redraw pose",
                    tint = Color(0xFFFACC15)
                )
            }
        }
        IconButton(onClick = onToggleDarkOutline, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Contrast,
                contentDescription = "Toggle white/black outline",
                tint = if (transform.isDarkOutline) Color(0xFFFACC15) else Color.White
            )
        }
        IconButton(onClick = onToggleEditOverlay, modifier = Modifier.size(32.dp)) {
            Icon(
                if (isEditingOverlay) Icons.Default.OpenWith else Icons.Default.Lock,
                contentDescription = if (isEditingOverlay) "Lock overlay" else "Move/resize overlay",
                tint = if (isEditingOverlay) Color(0xFFFACC15) else Color.White.copy(alpha = 0.75f)
            )
        }
        IconButton(onClick = onMirrorToggle, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Flip,
                contentDescription = "Mirror overlay",
                tint = if (transform.isMirrored) Color(0xFF38BDF8) else Color.White
            )
        }
        IconButton(onClick = onResetTransform, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Reset overlay",
                tint = Color.White
            )
        }
        IconButton(onClick = onExtractPoseFromPhoto, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.AutoFixHigh,
                contentDescription = "Extract pose from photo",
                tint = Color(0xFFC4B5FD)
            )
        }
        IconButton(onClick = onPickGhostImage, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Image,
                contentDescription = "Import ghost photo",
                tint = Color(0xFF38BDF8)
            )
        }
    }
}

@Composable
private fun PosePresetRow(
    activePreset: PosePreset,
    selectedPack: PosePack,
    selectedPoseId: String,
    myPoses: List<PoseTemplate>,
    hasGhostImage: Boolean,
    onOpenPacks: () -> Unit,
    onOpenAi: () -> Unit,
    onSelectTemplate: (PoseTemplate) -> Unit,
    onSelectPreset: (PosePreset) -> Unit
) {
    val packPoses = remember(selectedPack, myPoses) {
        PoseCatalog.posesForPack(selectedPack, myPoses)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // AI Suggest button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1E1B4B))
                .border(1.dp, Color(0xFFA78BFA), RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenAi)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = "AI Pose Suggestions",
                tint = Color(0xFFC4B5FD),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "AI",
                color = Color(0xFFC4B5FD),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Pose Packs menu button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenPacks)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                Icons.Default.Collections,
                contentDescription = "Pose Packs",
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Packs",
                color = Color(0xFF38BDF8),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Off pill
        PresetChip(
            label = PosePreset.NONE.label,
            selected = activePreset == PosePreset.NONE,
            onClick = { onSelectPreset(PosePreset.NONE) }
        )

        // Quick pills for active pack's poses
        packPoses.forEach { pose ->
            PresetChip(
                label = pose.name,
                selected = activePreset == PosePreset.TEMPLATE && pose.id == selectedPoseId,
                onClick = { onSelectTemplate(pose) }
            )
        }

        // Draw pill
        PresetChip(
            label = PosePreset.CUSTOM_DRAW.label,
            selected = activePreset == PosePreset.CUSTOM_DRAW,
            onClick = { onSelectPreset(PosePreset.CUSTOM_DRAW) }
        )

        // Ghost pill
        PresetChip(
            label = if (hasGhostImage) PosePreset.GHOST_IMAGE.label else "+ Ghost",
            selected = activePreset == PosePreset.GHOST_IMAGE,
            onClick = { onSelectPreset(PosePreset.GHOST_IMAGE) }
        )
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0xFF38BDF8) else Color(0xFF1E293B))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun BottomShutterBar(
    lastCapturedUri: Uri?,
    isCapturing: Boolean,
    onThumbnailClick: () -> Unit,
    onShutterClick: () -> Unit,
    onSwitchCamera: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Corner thumbnail
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1E293B))
                .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                .clickable(enabled = lastCapturedUri != null, onClick = onThumbnailClick),
            contentAlignment = Alignment.Center
        ) {
            if (lastCapturedUri != null) {
                AsyncImage(
                    model = lastCapturedUri,
                    contentDescription = "Last photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Shutter button
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .border(4.dp, Color.White, CircleShape)
                .padding(6.dp)
                .clip(CircleShape)
                .background(if (isCapturing) Color.Gray else Color.White)
                .clickable(enabled = !isCapturing, onClick = onShutterClick)
        )

        // Flip camera button
        IconButton(
            onClick = onSwitchCamera,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E293B))
        ) {
            Icon(
                Icons.Default.Cameraswitch,
                contentDescription = "Switch camera",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun PermissionGate(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Camera permission is required for PoseFrame.",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Button(onClick = onRequestPermission) {
                Text("Grant Camera Permission")
            }
            Button(onClick = onOpenSettings) {
                Text("Open App Settings")
            }
        }
    }
}
