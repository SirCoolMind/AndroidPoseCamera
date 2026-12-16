package com.posecamera.s24.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.posecamera.s24.model.LevelState
import com.posecamera.s24.model.NormalizedPoint
import com.posecamera.s24.model.OverlayTransform
import com.posecamera.s24.model.PosePreset
import com.posecamera.s24.model.PoseTemplate

@Composable
fun PoseOverlayCanvas(
    preset: PosePreset,
    selectedPoseId: String,
    customPoses: List<PoseTemplate> = emptyList(),
    ghostImageUri: Uri?,
    lockedBgBitmap: Bitmap? = null,
    customStrokes: List<List<NormalizedPoint>>,
    transform: OverlayTransform,
    isEditingOverlay: Boolean,
    isDrawingPose: Boolean,
    showGrid: Boolean,
    showLevel: Boolean,
    levelState: LevelState,
    onTransformChange: (OverlayTransform) -> Unit,
    onAddStroke: (List<NormalizedPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStroke = remember { mutableStateListOf<NormalizedPoint>() }

    val gestureModifier = when {
        isDrawingPose -> {
            Modifier.pointerInput(isDrawingPose) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        activeStroke.clear()
                        activeStroke.add(
                            NormalizedPoint(
                                (startOffset.x / size.width).coerceIn(0f, 1f),
                                (startOffset.y / size.height).coerceIn(0f, 1f)
                            )
                        )
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pt = change.position
                        activeStroke.add(
                            NormalizedPoint(
                                (pt.x / size.width).coerceIn(0f, 1f),
                                (pt.y / size.height).coerceIn(0f, 1f)
                            )
                        )
                    },
                    onDragEnd = {
                        if (activeStroke.size >= 2) {
                            onAddStroke(activeStroke.toList())
                        }
                        activeStroke.clear()
                    },
                    onDragCancel = {
                        activeStroke.clear()
                    }
                )
            }
        }

        isEditingOverlay && preset != PosePreset.NONE -> {
            Modifier.pointerInput(preset, isEditingOverlay) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransformChange(
                        transform.copy(
                            scale = (transform.scale * zoom).coerceIn(0.35f, 3.0f),
                            offsetX = transform.offsetX + pan.x,
                            offsetY = transform.offsetY + pan.y
                        )
                    )
                }
            }
        }

        else -> Modifier
    }

    Box(
        modifier = modifier
            .then(if (isDrawingPose) Modifier.background(Color.Black.copy(alpha = 0.28f)) else Modifier)
            .then(gestureModifier)
    ) {
        // SOVS Background-Lock ("Stranger Mode") semi-transparent scene anchor
        if (lockedBgBitmap != null && !isDrawingPose) {
            Image(
                bitmap = lockedBgBitmap.asImageBitmap(),
                contentDescription = "Locked background guide",
                contentScale = ContentScale.Crop,
                alpha = 0.35f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Ghost reference photo layer
        if (preset == PosePreset.GHOST_IMAGE && ghostImageUri != null) {
            AsyncImage(
                model = ghostImageUri,
                contentDescription = "Ghost pose reference",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = transform.opacity
                        translationX = transform.offsetX
                        translationY = transform.offsetY
                        scaleX = if (transform.isMirrored) -transform.scale else transform.scale
                        scaleY = transform.scale
                    }
            )
        } else if (preset == PosePreset.TEMPLATE && !isDrawingPose) {
            PoseOverlayArtwork(
                poseId = selectedPoseId,
                transform = transform,
                customPoses = customPoses,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Vector custom strokes + grid + level
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (showGrid && !isDrawingPose) {
                drawRuleOfThirdsGrid()
            }

            if (isDrawingPose || preset == PosePreset.CUSTOM_DRAW) {
                drawCustomStrokes(
                    strokes = customStrokes,
                    activeStroke = if (isDrawingPose) activeStroke else emptyList(),
                    transform = if (isDrawingPose) OverlayTransform(opacity = 0.95f) else transform
                )
            }

            if (showLevel && !isDrawingPose) {
                drawHorizonLevel(levelState)
            }
        }
    }
}

private fun DrawScope.drawRuleOfThirdsGrid() {
    val gridColor = Color.White.copy(alpha = 0.28f)
    val stroke = 1.dp.toPx()
    val w = size.width
    val h = size.height

    drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
    drawLine(gridColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), stroke)
    drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
    drawLine(gridColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), stroke)
}

private fun DrawScope.drawHorizonLevel(level: LevelState) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val lineHalf = 36.dp.toPx()
    val color = if (level.isLevel) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.75f)
    val stroke = 2.dp.toPx()

    // Fixed center reference ticks
    drawLine(
        color = color.copy(alpha = 0.45f),
        start = Offset(cx - lineHalf - 10.dp.toPx(), cy),
        end = Offset(cx - lineHalf - 2.dp.toPx(), cy),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = 0.45f),
        start = Offset(cx + lineHalf + 2.dp.toPx(), cy),
        end = Offset(cx + lineHalf + 10.dp.toPx(), cy),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )

    // Rotating horizon bar
    rotate(degrees = -level.rollDegrees, pivot = Offset(cx, cy)) {
        drawLine(
            color = color,
            start = Offset(cx - lineHalf, cy),
            end = Offset(cx + lineHalf, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

private fun DrawScope.drawCustomStrokes(
    strokes: List<List<NormalizedPoint>>,
    activeStroke: List<NormalizedPoint>,
    transform: OverlayTransform
) {
    val strokeColor = if (transform.isDarkOutline) {
        Color.Black.copy(alpha = transform.opacity)
    } else {
        Color.White.copy(alpha = transform.opacity)
    }
    val shadowColor = if (transform.isDarkOutline) {
        Color.White.copy(alpha = transform.opacity * 0.35f)
    } else {
        Color.Black.copy(alpha = transform.opacity * 0.35f)
    }
    val strokePx = 2.4.dp.toPx()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val mirror = if (transform.isMirrored) -1f else 1f

    fun mapPoint(pt: NormalizedPoint): Offset {
        val rawX = pt.x * size.width
        val rawY = pt.y * size.height
        val dx = (rawX - cx) * transform.scale * mirror
        val dy = (rawY - cy) * transform.scale
        return Offset(cx + dx + transform.offsetX, cy + dy + transform.offsetY)
    }

    fun renderStroke(points: List<NormalizedPoint>) {
        if (points.size < 2) return
        val path = Path().apply {
            val first = mapPoint(points.first())
            moveTo(first.x, first.y)
            for (i in 1 until points.size) {
                val prev = mapPoint(points[i - 1])
                val curr = mapPoint(points[i])
                val midX = (prev.x + curr.x) / 2f
                val midY = (prev.y + curr.y) / 2f
                quadraticTo(prev.x, prev.y, midX, midY)
            }
            val last = mapPoint(points.last())
            lineTo(last.x, last.y)
        }
        drawPath(
            path,
            shadowColor,
            style = Stroke(strokePx + 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path,
            strokeColor,
            style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    strokes.forEach { renderStroke(it) }
    if (activeStroke.size >= 2) renderStroke(activeStroke)
}
