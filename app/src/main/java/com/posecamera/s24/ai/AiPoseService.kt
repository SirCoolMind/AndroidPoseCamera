package com.posecamera.s24.ai

import android.graphics.Bitmap
import android.util.Base64
import com.posecamera.s24.model.PoseCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

data class AiPoseSuggestion(
    val poseId: String,
    val title: String,
    val reason: String,
    val framingTip: String
)

object AiPoseService {

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = baseUrl.trim().trimEnd('/')
                require(cleanUrl.isNotBlank()) { "API Base URL is empty" }
                require(apiKey.isNotBlank()) { "API Key is empty" }

                val conn = (URL("$cleanUrl/models").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 20000
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                    setRequestProperty("Accept", "application/json")
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                conn.disconnect()

                if (code !in 200..299) {
                    error("HTTP $code: ${extractErrorMessage(body)}")
                }

                val root = JSONObject(body)
                val data = root.optJSONArray("data") ?: JSONArray()
                val models = buildList {
                    for (i in 0 until data.length()) {
                        val id = data.optJSONObject(i)?.optString("id").orEmpty()
                        if (id.isNotBlank()) {
                            add(id.removePrefix("models/"))
                        }
                    }
                }.distinct().sorted()

                if (models.isEmpty()) error("No models returned by endpoint")
                models
            }
        }

    suspend fun suggestPoses(
        config: AiConfig,
        frameBitmap: Bitmap
    ): Result<List<AiPoseSuggestion>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = config.baseUrl.trim().trimEnd('/')
            require(cleanUrl.isNotBlank()) { "API Base URL is required" }
            require(config.apiKey.isNotBlank()) { "API Key is required" }
            require(config.model.isNotBlank()) { "Model name is required" }

            val base64Jpeg = encodeDownscaledJpeg(frameBitmap, maxSide = 512, quality = 75)
            val catalogSummary = PoseCatalog.allPoses.joinToString("\n") { pose ->
                "- ${pose.id} (${pose.pack.label}: ${pose.name} — ${pose.tip})"
            }

            val promptText = """
                Analyze this live camera preview scene (background, lighting, space, indoor/outdoor, framing).
                Choose the 3 BEST matching pose IDs from the catalog below for a subject in this scene.

                Catalog:
                $catalogSummary

                Return ONLY a valid JSON array of exactly 3 objects with no markdown or extra prose:
                [{"poseId":"...","title":"...","reason":"...","framingTip":"..."}]
                Rules:
                - poseId MUST be one of the exact IDs from the catalog above.
                - reason: 1 concise sentence explaining why it fits this scene/lighting.
                - framingTip: short actionable camera/subject tip (under 10 words).
            """.trimIndent()

            val contentArray = JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", promptText))
                put(
                    JSONObject()
                        .put("type", "image_url")
                        .put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg")
                        )
                )
            }

            val payload = JSONObject().apply {
                put("model", config.model.trim())
                put("temperature", 0.4)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", contentArray)
                    )
                )
            }

            val conn = (URL("$cleanUrl/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20000
                readTimeout = 45000
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }

            conn.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                error("HTTP $code: ${extractErrorMessage(body)}")
            }

            val root = JSONObject(body)
            val rawContent = root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            parseSuggestions(rawContent)
        }
    }

    private fun encodeDownscaledJpeg(source: Bitmap, maxSide: Int, quality: Int): String {
        val longest = max(source.width, source.height)
        val scaled = if (longest > maxSide && longest > 0) {
            val scale = maxSide.toFloat() / longest.toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (scaled !== source) {
            scaled.recycle()
        }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseSuggestions(raw: String): List<AiPoseSuggestion> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = cleaned.indexOf('[')
        val endIdx = cleaned.lastIndexOf(']')
        if (startIdx == -1 || endIdx <= startIdx) {
            error("AI did not return a JSON array")
        }

        val jsonArray = JSONArray(cleaned.substring(startIdx, endIdx + 1))
        val fallbacks = listOf("editorial_jawline", "street_walk", "couple_backhug")
        val results = mutableListOf<AiPoseSuggestion>()

        for (i in 0 until minOf(3, jsonArray.length())) {
            val obj = jsonArray.getJSONObject(i)
            val rawId = obj.optString("poseId").trim()
            val validTemplate = PoseCatalog.byId(rawId)
                ?: PoseCatalog.byId(fallbacks.getOrElse(i) { "editorial_jawline" })!!

            results.add(
                AiPoseSuggestion(
                    poseId = validTemplate.id,
                    title = obj.optString("title").ifBlank { validTemplate.name },
                    reason = obj.optString("reason").ifBlank { validTemplate.tip },
                    framingTip = obj.optString("framingTip").ifBlank { validTemplate.tip }
                )
            )
        }

        if (results.isEmpty()) error("No pose suggestions parsed")
        return results
    }

    private fun extractErrorMessage(body: String): String {
        if (body.isBlank()) return "Empty error response"
        return runCatching {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: body.take(180)
        }.getOrDefault(body.take(180))
    }
}
