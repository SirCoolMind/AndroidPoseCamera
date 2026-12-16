package com.posecamera.s24.image

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

object LineArtExtractor {

    /**
     * Converts any reference photo into a transparent-background pure white line-art bitmap.
     * [sensitivity] in 0.2f..0.9f controls line density (higher = more detail, lower = cleaner silhouette).
     */
    suspend fun extractLineArt(source: Bitmap, sensitivity: Float = 0.55f): Bitmap =
        withContext(Dispatchers.Default) {
            val maxSide = 720
            val longest = max(source.width, source.height)
            val scaled = if (longest > maxSide && longest > 0) {
                val scale = maxSide.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).roundToInt().coerceAtLeast(3),
                    (source.height * scale).roundToInt().coerceAtLeast(3),
                    true
                )
            } else {
                source
            }

            val w = scaled.width
            val h = scaled.height
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            if (scaled !== source) {
                scaled.recycle()
            }

            // Grayscale luminance
            val gray = FloatArray(w * h)
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                gray[i] = 0.299f * r + 0.587f * g + 0.114f * b
            }

            // 3x3 Gaussian-like smoothing to suppress noisy texture
            val smooth = FloatArray(w * h)
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    smooth[idx] = (
                        gray[idx - w - 1] + 2f * gray[idx - w] + gray[idx - w + 1] +
                            2f * gray[idx - 1] + 4f * gray[idx] + 2f * gray[idx + 1] +
                            gray[idx + w - 1] + 2f * gray[idx + w] + gray[idx + w + 1]
                        ) / 16f
                }
            }

            // Sobel gradient -> crisp white RGBA lines
            val threshold = (1f - sensitivity.coerceIn(0.15f, 0.92f)) * 120f + 16f
            val gain = 3.2f
            val outPixels = IntArray(w * h)

            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val tl = smooth[idx - w - 1]
                    val tc = smooth[idx - w]
                    val tr = smooth[idx - w + 1]
                    val ml = smooth[idx - 1]
                    val mr = smooth[idx + 1]
                    val bl = smooth[idx + w - 1]
                    val bc = smooth[idx + w]
                    val br = smooth[idx + w + 1]

                    val gx = -tl + tr - 2f * ml + 2f * mr - bl + br
                    val gy = -tl - 2f * tc - tr + bl + 2f * bc + br
                    val mag = hypot(gx.toDouble(), gy.toDouble()).toFloat()

                    val alpha = ((mag - threshold) * gain).roundToInt().coerceIn(0, 255)
                    outPixels[idx] = if (alpha > 12) (alpha shl 24) or 0x00FFFFFF else 0
                }
            }

            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(outPixels, 0, w, 0, 0, w, h)
            }
        }
}
