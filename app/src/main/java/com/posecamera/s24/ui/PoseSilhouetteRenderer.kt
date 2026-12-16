package com.posecamera.s24.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.posecamera.s24.model.OverlayTransform
import com.posecamera.s24.model.PoseCatalog
import com.posecamera.s24.model.PoseTemplate
import java.io.File
import kotlin.math.min

@Composable
fun PoseOverlayArtwork(
    poseId: String,
    transform: OverlayTransform,
    customPoses: List<PoseTemplate> = emptyList(),
    modifier: Modifier = Modifier
) {
    val template = PoseCatalog.byId(poseId, customPoses)
    val drawableRes = template?.drawableRes
    val filePath = template?.filePath
    val tintFilter = if (transform.isDarkOutline) ColorFilter.tint(Color.Black) else null

    val transformModifier = modifier
        .fillMaxSize()
        .graphicsLayer {
            alpha = transform.opacity
            translationX = transform.offsetX
            translationY = transform.offsetY
            scaleX = if (transform.isMirrored) -transform.scale else transform.scale
            scaleY = transform.scale
        }

    when {
        filePath != null -> {
            AsyncImage(
                model = File(filePath),
                contentDescription = template.name,
                contentScale = ContentScale.Fit,
                colorFilter = tintFilter,
                modifier = transformModifier
            )
        }

        drawableRes != null -> {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = template.name,
                contentScale = ContentScale.Fit,
                colorFilter = tintFilter,
                modifier = transformModifier
            )
        }

        else -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val cx = size.width / 2f + transform.offsetX
                val cy = size.height / 2f + transform.offsetY
                val s = transform.scale
                val radius = min(size.width, size.height) * 0.33f * s
                val strokePx = (size.minDimension * 0.005f).coerceIn(1.5.dp.toPx(), 2.2.dp.toPx())
                val shadowPx = strokePx + 1.8.dp.toPx()

                val strokeColor = if (transform.isDarkOutline) {
                    Color.Black.copy(alpha = transform.opacity)
                } else {
                    Color.White.copy(alpha = transform.opacity)
                }
                val shadowColor = if (transform.isDarkOutline) {
                    Color.White.copy(alpha = transform.opacity * 0.38f)
                } else {
                    Color.Black.copy(alpha = transform.opacity * 0.38f)
                }

                drawCircle(shadowColor, radius, Offset(cx, cy), style = Stroke(shadowPx))
                drawCircle(strokeColor, radius, Offset(cx, cy), style = Stroke(strokePx))

                val tick = 10.dp.toPx() * s
                val cross = Path().apply {
                    moveTo(cx - tick, cy)
                    lineTo(cx + tick, cy)
                    moveTo(cx, cy - tick)
                    lineTo(cx, cy + tick)
                }
                drawPath(cross, shadowColor, style = Stroke(shadowPx, cap = StrokeCap.Round))
                drawPath(cross, strokeColor, style = Stroke(strokePx, cap = StrokeCap.Round))
            }
        }
    }
}
