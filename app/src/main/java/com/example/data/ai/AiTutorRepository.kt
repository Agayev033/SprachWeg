package com.example.data.ai

import android.util.Log
import com.example.core.AiProviderType
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.data.database.DownloadDao
import com.example.data.preferences.UserSettings
import com.example.data.security.KeystoreSecretVault
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

private const val TAG = "AiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403|404)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

data class TutorReply(
    val text: String,
    val correctionNote: String,
    val providerUsed: String,
)

data class WritingEvaluation(
    val score: Int,
    val feedback: String,
    val providerUsed: String,
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L,
)

class AiTutorRepository(
    private val secretVault: KeystoreSecretVault,
    private val downloadDao: DownloadDao,
    val localGgufEngine: LocalGgufEngine = StandardLocalGgufBridge(),
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (AiProviderCatalog.usesMinimalThinking(modelName)) ThinkingLevel.MINIMAL else ThinkingLevel.LOW

    private fun createGeminiModel(modelName: String, systemText: String?): GenerativeModel {
        val level = thinkingLevelFor(modelName)
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemText?.let { content { text(it) } },
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_MATCH(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun NON_TRANSIENT_HTTP_STATUS_MATCH(msg: String): Boolean =
        NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)

    private suspend fun runGeminiWithFallback(
        selectedModel: String,
        systemPrompt: String?,
        prompt: String,
        onStreamChunk: (String) -> Unit,
    ): Pair<String, String> {
        val primaryId = AiProviderCatalog.normalizeBuiltinGeminiModel(selectedModel)
        val fallbackId = AiProviderCatalog.FALLBACK_BUILTIN_GEMINI_MODEL
        val primary = createGeminiModel(primaryId, systemPrompt)
        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                val acc = StringBuilder()
                primary.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onStreamChunk(acc.toString())
                    }
                }
                acc.toString()
            }
            return text to primaryId
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (primaryId == fallbackId) throw e
            Log.w(TAG, "Primary Gemini ($primaryId) timed out; falling back to $fallbackId", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (primaryId == fallbackId || !isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Gemini ($primaryId) hit transient error; falling back to $fallbackId", e)
        }
        // Reset stream preview cleanly before fallback emits
        onStreamChunk("")
        val fallback = createGeminiModel(fallbackId, systemPrompt)
        val text = withTimeout(FALLBACK_TIMEOUT_MS) {
            val acc = StringBuilder()
            fallback.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onStreamChunk(acc.toString())
                }
            }
            acc.toString()
        }
        return text to fallbackId
    }

    suspend fun chat(
        userMessage: String,
        scenario: String,
        level: CefrLevel,
        supportLanguage: SupportLanguage,
        settings: UserSettings,
        isOnline: Boolean,
        history: List<Pair<String, String>> = emptyList(),
        onStreamChunk: (String) -> Unit = {},
    ): Result<TutorReply> {
        val provider = settings.preferredAiProvider
        val spec = AiTutorScenarios.byId(scenario)
        val supportName = when (supportLanguage) {
            SupportLanguage.EN -> "English"
            SupportLanguage.AZ -> "Azerbaijani"
            SupportLanguage.TR -> "Turkish"
        }
        val roleLine = if (scenario == "Writing Evaluation") {
            "You are grading a German writing submission."
        } else {
            "Scenario: ${spec.id}. ${spec.roleInstruction}"
        }
        val systemPrompt = """
            You are SprachWeg, a calm, encouraging, expert German language tutor.
            Learner CEFR level: ${level.code} (${level.germanName}).
            $roleLine
            Explanation language: $supportName.
            Stay in character for the scenario and reply naturally in German matched to CEFR ${level.code} (2-3 crisp sentences).
            On the final line prefixed with "NOTE:", add a short grammar/vocabulary tip or gentle correction in $supportName.
        """.trimIndent()

        if (provider == AiProviderType.OFFLINE_RULES) {
            return Result.success(
                AiTutorScenarios.buildOfflineReply(
                    scenarioId = scenario,
                    userMessage = userMessage,
                    level = level,
                    supportLanguage = supportLanguage,
                    turnSeed = history.size,
                )
            )
        }

        // Only Local GGUF can run when offlineModeOnly is enabled or there is no internet.
        // Surface an honest error for cloud providers instead of silently pretending they answered.
        val isLocal = provider == AiProviderType.LOCAL_GGUF
        if (!isLocal && settings.offlineModeOnly) {
            return Result.failure(
                IllegalStateException(
                    "Offline Mode is ON, so ${provider.displayName} is paused. Disable Offline Mode in Profile → Settings, or switch to Offline Tutor / Local GGUF."
                )
            )
        }
        if (!isLocal && !isOnline && provider != AiProviderType.CUSTOM_COMPAT) {
            // Allow custom compatible endpoints to attempt local LAN hosts like Ollama/LM Studio even if metered/no-internet check fluctuates
            return Result.failure(
                IllegalStateException(
                    "No active internet connection for ${provider.displayName}. Check your connection or switch to Local GGUF / Offline Tutor."
                )
            )
        }

        val recentHistory = history.takeLast(6)
        val contextualUserPrompt = buildString {
            if (scenario != "Writing Evaluation") {
                append("[Roleplay scenario: ").append(spec.id).append(" | CEFR ").append(level.code).append("]\n")
            }
            if (recentHistory.isNotEmpty()) {
                append("Recent conversation:\n")
                recentHistory.forEach { (role, text) ->
                    val speaker = if (role == "user") "Learner" else "Tutor"
                    append(speaker).append(": ").append(text.take(260)).append('\n')
                }
                append('\n')
            }
            append("Learner: ").append(userMessage)
        }

        val configuredModel = settings.modelFor(provider, AiProviderCatalog.defaultModel(provider))
        val configuredBase = settings.baseUrlFor(provider, AiProviderCatalog.defaultBaseUrl(provider))

        return try {
            when (provider) {
                AiProviderType.GEMINI_BUILTIN -> {
                    val (raw, usedModel) = runGeminiWithFallback(
                        selectedModel = configuredModel,
                        systemPrompt = systemPrompt,
                        prompt = contextualUserPrompt,
                        onStreamChunk = onStreamChunk,
                    )
                    if (raw.isBlank()) {
                        Result.failure(
                            IllegalStateException("Gemini ($usedModel) returned an empty response. Try another model in API Settings.")
                        )
                    } else {
                        val (main, note) = splitNote(raw)
                        Result.success(TutorReply(main, note, "Gemini ($usedModel) · ${spec.labelEn}"))
                    }
                }
                AiProviderType.GEMINI_BYOK -> {
                    val key = secretVault.getApiKey(provider)
                        ?: return Result.failure(
                            IllegalStateException("No Gemini API key saved yet. Tap API Settings to add your key.")
                        )
                    val raw = callGeminiDirect(configuredBase, configuredModel, key, systemPrompt, contextualUserPrompt)
                    val (main, note) = splitNote(raw)
                    Result.success(TutorReply(main, note, "Gemini API ($configuredModel) · ${spec.labelEn}"))
                }
                AiProviderType.LOCAL_GGUF -> {
                    val activeItem = resolveActiveGgufModel(settings.activeGgufModelId)
                        ?: return Result.failure(
                            IllegalStateException("No downloaded GGUF model found. Download or import one in Downloads & Storage, then try again.")
                        )
                    val res = localGgufEngine.generateReply(
                        systemPrompt = systemPrompt,
                        userPrompt = contextualUserPrompt,
                        localPath = activeItem.localPath,
                    )
                    res.map { raw ->
                        val (main, note) = splitNote(raw)
                        TutorReply(main, note, "Local GGUF · ${activeItem.title.substringBefore(" (")}")
                    }
                }
                AiProviderType.OPENAI,
                AiProviderType.OPENROUTER,
                AiProviderType.CUSTOM_COMPAT -> {
                    val key = secretVault.getApiKey(provider)
                    if (key.isNullOrBlank() && !isLocalHostUrl(configuredBase)) {
                        return Result.failure(
                            IllegalStateException("No API key saved for ${provider.displayName}. Tap API Settings to add one.")
                        )
                    }
                    val raw = callOpenAiCompatible(configuredBase, configuredModel, key.orEmpty(), systemPrompt, contextualUserPrompt)
                    val (main, note) = splitNote(raw)
                    Result.success(TutorReply(main, note, "${provider.displayName} ($configuredModel) · ${spec.labelEn}"))
                }
                AiProviderType.ANTHROPIC -> {
                    val key = secretVault.getApiKey(provider)
                        ?: return Result.failure(
                            IllegalStateException("No API key saved for Anthropic Claude. Tap API Settings to add one.")
                        )
                    val raw = callAnthropic(configuredBase, configuredModel, key, systemPrompt, contextualUserPrompt)
                    val (main, note) = splitNote(raw)
                    Result.success(TutorReply(main, note, "Claude ($configuredModel) · ${spec.labelEn}"))
                }
                AiProviderType.OFFLINE_RULES -> Result.success(
                    AiTutorScenarios.buildOfflineReply(
                        scenarioId = scenario,
                        userMessage = userMessage,
                        level = level,
                        supportLanguage = supportLanguage,
                        turnSeed = history.size,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI tutor request failed for ${provider.id} ($configuredModel)", e)
            Result.failure(IllegalStateException(formatAiError(provider, configuredModel, e), e))
        }
    }

    suspend fun testConnection(
        provider: AiProviderType,
        settings: UserSettings,
        isOnline: Boolean,
        overrideBaseUrl: String? = null,
        overrideModel: String? = null,
        overrideApiKey: String? = null,
    ): ConnectionTestResult {
        val startedAt = System.currentTimeMillis()
        val model = overrideModel?.trim().takeUnless { it.isNullOrBlank() }
            ?: settings.modelFor(provider, AiProviderCatalog.defaultModel(provider))
        val baseUrl = overrideBaseUrl?.trim().takeUnless { it.isNullOrBlank() }
            ?: settings.baseUrlFor(provider, AiProviderCatalog.defaultBaseUrl(provider))

        if (provider == AiProviderType.OFFLINE_RULES) {
            return ConnectionTestResult(true, "Offline Rule Tutor is ready — zero network needed.", 0L)
        }
        if (provider == AiProviderType.LOCAL_GGUF) {
            val active = resolveActiveGgufModel(settings.activeGgufModelId)
                ?: return ConnectionTestResult(false, "No GGUF model downloaded yet. Download one in Downloads & Storage.")
            return when (val status = localGgufEngine.inspectModel(active.title, active.localPath)) {
                is GgufRuntimeStatus.Ready -> ConnectionTestResult(true, "Ready: ${active.title}", System.currentTimeMillis() - startedAt)
                is GgufRuntimeStatus.DownloadedRuntimeUnavailable -> ConnectionTestResult(
                    false,
                    "Model file found, but native llama.cpp (.so) is not bundled in this build."
                )
                is GgufRuntimeStatus.FileMissing -> ConnectionTestResult(false, "Saved model file is missing from storage.")
                GgufRuntimeStatus.NoModelSelected -> ConnectionTestResult(false, "No GGUF model selected.")
            }
        }
        if (!isOnline && !isLocalHostUrl(baseUrl)) {
            return ConnectionTestResult(false, "No active internet connection detected.")
        }

        return try {
            val reply = when (provider) {
                AiProviderType.GEMINI_BUILTIN -> {
                    val (text, usedModel) = runGeminiWithFallback(
                        selectedModel = model,
                        systemPrompt = "Reply with only OK.",
                        prompt = "Ping",
                        onStreamChunk = {},
                    )
                    if (text.isBlank()) throw IllegalStateException("Empty response from $usedModel.")
                    "$usedModel responded: \"${text.trim().take(40)}\""
                }
                AiProviderType.GEMINI_BYOK -> {
                    val key = overrideApiKey?.trim()?.takeIf { it.isNotEmpty() } ?: secretVault.getApiKey(provider)
                        ?: return ConnectionTestResult(false, "Enter or save a Gemini API key first.")
                    val text = callGeminiDirect(baseUrl, model, key, "Reply with only OK.", "Ping")
                    "$model responded: \"${text.trim().take(40)}\""
                }
                AiProviderType.OPENAI,
                AiProviderType.OPENROUTER,
                AiProviderType.CUSTOM_COMPAT -> {
                    val key = overrideApiKey?.trim()?.takeIf { it.isNotEmpty() } ?: secretVault.getApiKey(provider).orEmpty()
                    if (key.isBlank() && !isLocalHostUrl(baseUrl)) {
                        return ConnectionTestResult(false, "Enter or save an API key for ${provider.displayName} first.")
                    }
                    val text = callOpenAiCompatible(baseUrl, model, key, "Reply with only OK.", "Ping")
                    "$model responded: \"${text.trim().take(40)}\""
                }
                AiProviderType.ANTHROPIC -> {
                    val key = overrideApiKey?.trim()?.takeIf { it.isNotEmpty() } ?: secretVault.getApiKey(provider)
                        ?: return ConnectionTestResult(false, "Enter or save an Anthropic API key first.")
                    val text = callAnthropic(baseUrl, model, key, "Reply with only OK.", "Ping")
                    "$model responded: \"${text.trim().take(40)}\""
                }
                else -> "OK"
            }
            val elapsed = System.currentTimeMillis() - startedAt
            ConnectionTestResult(true, "Connected (${elapsed}ms) — $reply", elapsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - startedAt
            Log.e(TAG, "Connection test failed for ${provider.id} ($model)", e)
            ConnectionTestResult(false, formatAiError(provider, model, e), elapsed)
        }
    }

    private fun isLocalHostUrl(url: String): Boolean = AiProviderCatalog.isLocalHostUrl(url)

    private fun formatAiError(provider: AiProviderType, model: String, e: Exception): String {
        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is TimeoutCancellationException || e is RequestTimeoutException || "timeout" in lower || "deadline exceeded" in lower ->
                "${provider.displayName} timed out. Retry or choose a faster model in API Settings."
            e is UnknownHostException ->
                "Cannot reach server for ${provider.displayName}. Check your internet connection or Base URL."
            provider == AiProviderType.GEMINI_BUILTIN && ("app check" in lower || "403" in lower || "attestation" in lower || "permission_denied" in lower) ->
                "Built-in Gemini failed App Check (HTTP 403). Standalone/GitHub APKs do not receive AI Studio's debug token — tap API Settings to enter your own Gemini API key, OpenRouter/OpenAI key, or switch to Local GGUF / Offline Tutor."
            "401" in lower || "invalid api key" in lower || "api_key_invalid" in lower || "unauthenticated" in lower ->
                "API key rejected by ${provider.displayName} (HTTP 401). Double-check your key in API Settings."
            "403" in lower ->
                "Access denied by ${provider.displayName} (HTTP 403). Check your key permissions or quota."
            "404" in lower || "not found" in lower ->
                "Model '$model' was not found at ${provider.displayName} (HTTP 404). Pick another model in API Settings."
            e is QuotaExceededException || "429" in lower || "quota" in lower || "rate limit" in lower || "resource_exhausted" in lower ->
                "Rate limit or quota reached for ${provider.displayName} (HTTP 429). Wait a moment or pick a lighter model in API Settings."
            raw.isNotBlank() -> raw.take(260)
            else -> "${provider.displayName} failed (${e.javaClass.simpleName}). Check API Settings or switch to Offline Tutor."
        }
    }

    private suspend fun resolveActiveGgufModel(preferredId: String) =
        if (preferredId.isNotBlank()) {
            downloadDao.getById(preferredId)?.takeIf { it.status == "completed" && it.localPath.isNotBlank() }
        } else {
            null
        } ?: downloadDao.getAllOnce().firstOrNull {
            (it.category == "gguf_model" || it.category == "local_import") &&
                it.status == "completed" &&
                it.localPath.isNotBlank()
        }

    suspend fun evaluateWriting(
        userText: String,
        taskPrompt: String,
        level: CefrLevel,
        supportLanguage: SupportLanguage,
        settings: UserSettings,
        isOnline: Boolean,
    ): Result<WritingEvaluation> {
        val deterministic = DeterministicGermanChecker.evaluate(userText, level, supportLanguage)
        val provider = settings.preferredAiProvider
        val canUseLocalGguf = provider == AiProviderType.LOCAL_GGUF && NativeLlamaBridge.isAvailable
        if (provider == AiProviderType.OFFLINE_RULES || (!canUseLocalGguf && (settings.offlineModeOnly || (!isOnline && provider != AiProviderType.CUSTOM_COMPAT)))) {
            return Result.success(deterministic)
        }
        if (provider == AiProviderType.LOCAL_GGUF && !NativeLlamaBridge.isAvailable) {
            return Result.success(
                deterministic.copy(
                    feedback = deterministic.feedback + "\n\n(Native llama.cpp runtime is not bundled in this build — showing deterministic offline check.)"
                )
            )
        }
        val supportName = when (supportLanguage) {
            SupportLanguage.EN -> "English"
            SupportLanguage.AZ -> "Azerbaijani"
            SupportLanguage.TR -> "Turkish"
        }
        val prompt = """
            Evaluate this German writing submission at CEFR ${level.code}.
            Task: $taskPrompt
            Student text:
            $userText

            Provide:
            1) A score out of 100
            2) Grammar, spelling, noun capitalization, word order & naturalness feedback in $supportName
            3) A clean corrected German version.
        """.trimIndent()

        return chat(
            userMessage = prompt,
            scenario = "Writing Evaluation",
            level = level,
            supportLanguage = supportLanguage,
            settings = settings,
            isOnline = isOnline,
        ).map { reply ->
            val parsedScore = Regex("(\\d{2,3})\\s*/\\s*100").find(reply.text)?.groupValues?.get(1)?.toIntOrNull()
                ?: deterministic.score
            WritingEvaluation(
                score = parsedScore.coerceIn(0, 100),
                feedback = listOf(reply.text, reply.correctionNote).filter { it.isNotBlank() }.joinToString("\n\n"),
                providerUsed = reply.providerUsed,
            )
        }
    }

    private fun splitNote(raw: String): Pair<String, String> {
        val idx = raw.lastIndexOf("NOTE:")
        if (idx == -1) return raw.trim() to ""
        return raw.substring(0, idx).trim() to raw.substring(idx + 5).trim()
    }

    private suspend fun callGeminiDirect(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userMessage: String,
    ): String = withContext(Dispatchers.IO) {
        val url = AiProviderCatalog.buildGeminiGenerateUrl(baseUrl, model)
        val body = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                )
            )
        }.toString()
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${extractApiErrorMessage(raw)}")
            }
            val json = JSONObject(raw)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini returned no candidates.")
            val parts = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            buildString {
                for (i in 0 until parts.length()) {
                    val t = parts.getJSONObject(i).optString("text")
                    if (t.isNotEmpty()) append(t)
                }
            }.ifBlank { throw IllegalStateException("Gemini returned an empty response.") }
        }
    }

    private suspend fun callOpenAiCompatible(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userMessage: String,
    ): String = withContext(Dispatchers.IO) {
        val url = AiProviderCatalog.buildChatCompletionsUrl(baseUrl)
        val body = JSONObject().apply {
            put("model", model)
            put(
                "messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userMessage))
                }
            )
        }.toString()
        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
        if (apiKey.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $apiKey")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${extractApiErrorMessage(raw)}")
            }
            val json = JSONObject(raw)
            json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }

    private suspend fun callAnthropic(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userMessage: String,
    ): String = withContext(Dispatchers.IO) {
        val url = AiProviderCatalog.buildAnthropicMessagesUrl(baseUrl)
        val body = JSONObject().apply {
            put("model", model)
            put("max_tokens", 700)
            put("system", systemPrompt)
            put(
                "messages", JSONArray().apply {
                    put(JSONObject().put("role", "user").put("content", userMessage))
                }
            )
        }.toString()
        val request = Request.Builder()
            .url(url)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${extractApiErrorMessage(raw)}")
            }
            val json = JSONObject(raw)
            json.getJSONArray("content").getJSONObject(0).getString("text")
        }
    }

    private fun extractApiErrorMessage(raw: String): String = try {
        val obj = JSONObject(raw)
        val err = obj.opt("error")
        when (err) {
            is JSONObject -> err.optString("message").ifBlank { raw.take(200) }
            is String -> err.ifBlank { raw.take(200) }
            else -> obj.optString("message").ifBlank { raw.take(200) }
        }
    } catch (_: Exception) {
        raw.take(200)
    }
}

object DeterministicGermanChecker {
    private val commonNouns = listOf(
        "buch", "tisch", "haus", "wohnung", "kaffee", "wasser", "brot",
        "familie", "mutter", "vater", "schule", "straße", "bahnhof", "termin",
        "arzt", "arbeit", "zeit", "preis", "land", "meinung", "erfahrung",
    )

    fun evaluate(text: String, level: CefrLevel, supportLanguage: SupportLanguage): WritingEvaluation {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return WritingEvaluation(0, "Write at least one German sentence first.", "Offline Rule Checker")
        }
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val notes = mutableListOf<String>()
        var score = 88

        // Sentence start capitalization
        if (trimmed.first().isLowerCase()) {
            score -= 10
            notes += when (supportLanguage) {
                SupportLanguage.EN -> "Start your sentence with a capital letter."
                SupportLanguage.AZ -> "Cümləyə böyük hərflə başlayın."
                SupportLanguage.TR -> "Cümleye büyük harfle başlayın."
            }
        }
        // Noun capitalization check
        val uncapNouns = words.map { it.trim('.', ',', '!', '?', ';', ':') }
            .filter { w -> w.lowercase() in commonNouns && w.first().isLowerCase() }
            .distinct()
        if (uncapNouns.isNotEmpty()) {
            score -= (uncapNouns.size * 7).coerceAtMost(28)
            notes += "German nouns are always capitalized: ${uncapNouns.joinToString(", ")} → ${uncapNouns.joinToString(", ") { it.replaceFirstChar(Char::titlecase) }}."
        }
        // Punctuation check
        if (trimmed.last() !in listOf('.', '!', '?')) {
            score -= 5
            notes += "Finish with punctuation (., !, or ?)."
        }
        // Word count nuance for higher levels
        if (level.order >= 2 && words.size < 6) {
            score -= 8
            notes += "Try expanding with a connector like 'weil', 'aber', or 'obwohl' for ${level.code}."
        }
        // Positive umlaut usage check
        if (Regex("[äöüßÄÖÜ]").containsMatchIn(trimmed)) {
            score = (score + 4).coerceAtMost(96)
            notes += "Nice use of German special characters (ä/ö/ü/ß)."
        }
        if (notes.isEmpty()) {
            notes += "Solid capitalization, punctuation, and sentence length for deterministic offline checks."
        }
        return WritingEvaluation(
            score = score.coerceIn(25, 100),
            feedback = notes.joinToString(" • "),
            providerUsed = "Offline Rule Checker",
        )
    }
}
