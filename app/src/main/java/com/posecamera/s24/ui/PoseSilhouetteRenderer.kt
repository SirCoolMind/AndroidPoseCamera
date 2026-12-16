package com.posecamera.s24.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.posecamera.s24.model.OverlayTransform
import com.posecamera.s24.model.PoseCatalog
import kotlin.math.min

@Composable
fun PoseOverlayArtwork(
    poseId: String,
    transform: OverlayTransform,
    modifier: Modifier = Modifier
) {
    val template = PoseCatalog.byId(poseId)
    val drawableRes = template?.drawableRes

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = template.name,
            contentScale = ContentScale.Fit,
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = transform.opacity
                    translationX = transform.offsetX
                    translationY = transform.offsetY
                    scaleX = if (transform.isMirrored) -transform.scale else transform.scale
                    scaleY = transform.scale
                }
        )
    } else {
        Canvas(modifier = modifier.fillMaxSize()) {
            val cx = size.width / 2f + transform.offsetX
            val cy = size.height / 2f + transform.offsetY
            val s = transform.scale
            val radius = min(size.width, size.height) * 0.33f * s
            val strokePx = (size.minDimension * 0.005f).coerceIn(1.5.dp.toPx(), 2.2.dp.toPx())
            val shadowPx = strokePx + 1.8.dp.toPx()
            val strokeColor = Color.White.copy(alpha = transform.opacity)
            val shadowColor = Color.Black.copy(alpha = transform.opacity * 0.38f)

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
