package com.posecamera.s24.ai

import android.content.Context

data class AiConfig(
    val baseUrl: String = AiProviderPreset.GEMINI.baseUrl,
    val apiKey: String = "",
    val model: String = AiProviderPreset.GEMINI.defaultModel
)

enum class AiProviderPreset(
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>
) {
    GEMINI(
        label = "Gemini",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
    ),
    OPENAI(
        label = "OpenAI",
        baseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini")
    ),
    OPENROUTER(
        label = "OpenRouter",
        baseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "google/gemini-2.5-flash",
        suggestedModels = listOf(
            "google/gemini-2.5-flash",
            "openai/gpt-4o-mini",
            "anthropic/claude-3.5-sonnet"
        )
    ),
    CUSTOM(
        label = "Custom",
        baseUrl = "",
        defaultModel = "",
        suggestedModels = emptyList()
    )
}

object AiConfigStore {
    private const val PREFS_NAME = "poseframe_ai_prefs"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"

    fun load(context: Context): AiConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AiConfig(
            baseUrl = prefs.getString(KEY_BASE_URL, AiProviderPreset.GEMINI.baseUrl)
                ?: AiProviderPreset.GEMINI.baseUrl,
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            model = prefs.getString(KEY_MODEL, AiProviderPreset.GEMINI.defaultModel)
                ?: AiProviderPreset.GEMINI.defaultModel
        )
    }

    fun save(context: Context, config: AiConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, config.baseUrl.trim())
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putString(KEY_MODEL, config.model.trim())
            .apply()
    }
}
