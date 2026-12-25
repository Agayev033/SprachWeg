package com.example.data.ai

import com.example.core.AiProviderType

data class GeminiModelOption(
    val id: String,
    val label: String,
    val summary: String,
)

data class CustomApiPreset(
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
)

/**
 * Pure-Kotlin catalog of supported AI endpoints, model defaults, and safe URL/model helpers.
 * Built-in Gemini (Firebase AI Logic) strictly uses current supported Gemini models only.
 */
object AiProviderCatalog {
    const val DEFAULT_BUILTIN_GEMINI_MODEL = "gemini-4-hydrogen"
    const val FALLBACK_BUILTIN_GEMINI_MODEL = "gemini-3.5-flash-lite"

    val builtinGeminiModels: List<GeminiModelOption> = listOf(
        GeminiModelOption(
            id = "gemini-4-hydrogen",
            label = "Gemini 4 Hydrogen (Default)",
            summary = "Best balance of speed & German tutoring quality (LOW thinking).",
        ),
        GeminiModelOption(
            id = "gemini-3.5-flash-lite",
            label = "Gemini 3.5 Flash-Lite (Fast)",
            summary = "Lowest latency for quick replies & drills (MINIMAL thinking).",
        ),
        GeminiModelOption(
            id = "gemini-3.8-flash",
            label = "Gemini 3.8 Flash",
            summary = "Alternative general-use Gemini model (LOW thinking).",
        ),
    )

    val byokGeminiModels: List<String> = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-2.5-pro",
    )

    val customApiPresets: List<CustomApiPreset> = listOf(
        CustomApiPreset("Groq", "https://api.groq.com/openai/v1/", "llama-3.3-70b-versatile"),
        CustomApiPreset("DeepSeek", "https://api.deepseek.com/v1/", "deepseek-chat"),
        CustomApiPreset("Mistral", "https://api.mistral.ai/v1/", "mistral-small-latest"),
        CustomApiPreset("Together AI", "https://api.together.xyz/v1/", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
        CustomApiPreset("Ollama (Local)", "http://10.0.2.2:11434/v1/", "qwen2.5:7b"),
        CustomApiPreset("LM Studio", "http://10.0.2.2:1234/v1/", "local-model"),
    )

    fun defaultBaseUrl(provider: AiProviderType): String = when (provider) {
        AiProviderType.GEMINI_BUILTIN -> ""
        AiProviderType.GEMINI_BYOK -> "https://generativelanguage.googleapis.com/v1beta/"
        AiProviderType.OPENAI -> "https://api.openai.com/v1/"
        AiProviderType.ANTHROPIC -> "https://api.anthropic.com/v1/"
        AiProviderType.OPENROUTER -> "https://openrouter.ai/api/v1/"
        AiProviderType.CUSTOM_COMPAT -> "https://api.groq.com/openai/v1/"
        AiProviderType.LOCAL_GGUF, AiProviderType.OFFLINE_RULES -> ""
    }

    fun defaultModel(provider: AiProviderType): String = when (provider) {
        AiProviderType.GEMINI_BUILTIN -> DEFAULT_BUILTIN_GEMINI_MODEL
        AiProviderType.GEMINI_BYOK -> "gemini-2.5-flash"
        AiProviderType.OPENAI -> "gpt-4o-mini"
        AiProviderType.ANTHROPIC -> "claude-3-5-haiku-latest"
        AiProviderType.OPENROUTER -> "openai/gpt-4o-mini"
        AiProviderType.CUSTOM_COMPAT -> "llama-3.3-70b-versatile"
        AiProviderType.LOCAL_GGUF, AiProviderType.OFFLINE_RULES -> ""
    }

    fun supportsCustomBaseUrl(provider: AiProviderType): Boolean = when (provider) {
        AiProviderType.OPENAI,
        AiProviderType.OPENROUTER,
        AiProviderType.ANTHROPIC,
        AiProviderType.GEMINI_BYOK,
        AiProviderType.CUSTOM_COMPAT,
        -> true
        AiProviderType.GEMINI_BUILTIN,
        AiProviderType.LOCAL_GGUF,
        AiProviderType.OFFLINE_RULES,
        -> false
    }

    fun supportsModelSelection(provider: AiProviderType): Boolean =
        provider != AiProviderType.LOCAL_GGUF && provider != AiProviderType.OFFLINE_RULES

    fun normalizeBuiltinGeminiModel(raw: String): String {
        val cleaned = raw.trim().lowercase()
        return builtinGeminiModels.firstOrNull { it.id == cleaned }?.id ?: DEFAULT_BUILTIN_GEMINI_MODEL
    }

    /**
     * Returns whether a supported built-in Gemini model requires MINIMAL vs LOW thinking level.
     * gemini-4-hydrogen & gemini-3.8-flash reject MINIMAL with HTTP 400; gemini-3.5-flash-lite uses MINIMAL.
     */
    fun usesMinimalThinking(modelId: String): Boolean =
        modelId.trim().lowercase() == FALLBACK_BUILTIN_GEMINI_MODEL

    /**
     * Normalizes an OpenAI-compatible base URL into the exact `/chat/completions` endpoint URL.
     * Handles users pasting either `https://host/v1`, `https://host/v1/`, or full `.../chat/completions`.
     */
    fun buildChatCompletionsUrl(rawBaseUrl: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "https://api.openai.com/v1/chat/completions"
        if (trimmed.endsWith("/chat/completions", ignoreCase = true)) return trimmed
        return "$trimmed/chat/completions"
    }

    fun buildAnthropicMessagesUrl(rawBaseUrl: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "https://api.anthropic.com/v1/messages"
        if (trimmed.endsWith("/messages", ignoreCase = true)) return trimmed
        return "$trimmed/messages"
    }

    fun buildGeminiGenerateUrl(rawBaseUrl: String, model: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/').ifEmpty { "https://generativelanguage.googleapis.com/v1beta" }
        val cleanModel = model.trim().removePrefix("models/").ifEmpty { defaultModel(AiProviderType.GEMINI_BYOK) }
        return "$trimmed/models/$cleanModel:generateContent"
    }

    /**
     * Returns true when a custom endpoint points to a local machine / emulator host (Ollama, LM Studio, LAN)
     * where an API key is optional.
     */
    fun isLocalHostUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return "localhost" in lower || "127.0.0.1" in lower || "10.0.2.2" in lower || "192.168." in lower
    }

    /**
     * Returns true if the selected provider currently needs a saved API key for requests.
     * Local/on-device providers, built-in Gemini (Firebase AI Logic), and local custom endpoints do not.
     */
    fun requiresApiKeyNow(provider: AiProviderType, baseUrl: String): Boolean {
        if (!provider.requiresKey) return false
        if (provider == AiProviderType.CUSTOM_COMPAT && isLocalHostUrl(baseUrl)) return false
        return true
    }

    fun isMissingApiKey(provider: AiProviderType, baseUrl: String, hasSavedKey: Boolean): Boolean =
        requiresApiKeyNow(provider, baseUrl) && !hasSavedKey

    fun shortProviderHint(provider: AiProviderType): String = when (provider) {
        AiProviderType.GEMINI_BUILTIN -> "No API key needed inside AI Studio. Uses Firebase AI Logic + App Check."
        AiProviderType.GEMINI_BYOK -> "Uses your own Google AI Studio key (great for standalone/GitHub APKs)."
        AiProviderType.LOCAL_GGUF -> "Runs downloaded GGUF models on-device via llama.cpp JNI when bundled."
        AiProviderType.OPENAI -> "Standard OpenAI Chat Completions API (key encrypted on device)."
        AiProviderType.ANTHROPIC -> "Anthropic Messages API (key encrypted on device)."
        AiProviderType.OPENROUTER -> "Access 100+ models through one OpenRouter key."
        AiProviderType.CUSTOM_COMPAT -> "Works with Groq, DeepSeek, Mistral, Together AI, Ollama, or LM Studio."
        AiProviderType.OFFLINE_RULES -> "Instant scenario-aware German tutor with zero network or API needed."
    }
}
