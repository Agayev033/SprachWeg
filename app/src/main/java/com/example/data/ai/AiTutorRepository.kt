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
import java.util.concurrent.TimeUnit

private const val TAG = "AiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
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

class AiTutorRepository(
    private val secretVault: KeystoreSecretVault,
    private val downloadDao: DownloadDao,
    val localGgufEngine: LocalGgufEngine = StandardLocalGgufBridge(),
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun createGeminiModel(modelName: String, level: ThinkingLevel, systemText: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemText) },
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runGeminiWithFallback(
        systemPrompt: String,
        prompt: String,
        onStreamChunk: (String) -> Unit,
    ): String {
        val primary = createGeminiModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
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
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Gemini hit transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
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
    }

    suspend fun chat(
        userMessage: String,
        scenario: String,
        level: CefrLevel,
        supportLanguage: SupportLanguage,
        settings: UserSettings,
        isOnline: Boolean,
        onStreamChunk: (String) -> Unit = {},
    ): Result<TutorReply> {
        val provider = settings.preferredAiProvider
        val supportName = when (supportLanguage) {
            SupportLanguage.EN -> "English"
            SupportLanguage.AZ -> "Azerbaijani"
            SupportLanguage.TR -> "Turkish"
        }
        val systemPrompt = """
            You are SprachWeg, a calm, encouraging, expert German language tutor.
            Learner CEFR level: ${level.code} (${level.germanName}).
            Scenario: $scenario.
            Explanation language: $supportName.
            Reply naturally in German matched to CEFR ${level.code}, keeping sentences crisp and helpful.
            On the final line prefixed with "NOTE:", add a short grammar/vocabulary tip or gentle correction in $supportName (do not interrupt the conversation).
        """.trimIndent()

        if (provider == AiProviderType.OFFLINE_RULES || settings.offlineModeOnly || !isOnline && provider != AiProviderType.LOCAL_GGUF) {
            val offline = evaluateOfflineConversation(userMessage, scenario, level, supportLanguage)
            return Result.success(offline)
        }

        return try {
            when (provider) {
                AiProviderType.GEMINI_BUILTIN -> {
                    val raw = runGeminiWithFallback(systemPrompt, userMessage, onStreamChunk)
                    if (raw.isBlank()) {
                        Result.failure(IllegalStateException("Gemini returned an empty response."))
                    } else {
                        val (main, note) = splitNote(raw)
                        Result.success(TutorReply(main, note, "Gemini (Firebase AI Logic)"))
                    }
                }
                AiProviderType.LOCAL_GGUF -> {
                    val item = if (settings.activeGgufModelId.isNotBlank()) downloadDao.getById(settings.activeGgufModelId) else null
                    val res = localGgufEngine.generateReply(systemPrompt, userMessage, item?.localPath.orEmpty())
                    res.map { raw ->
                        val (main, note) = splitNote(raw)
                        TutorReply(main, note, "Local GGUF")
                    }
                }
                AiProviderType.OPENAI,
                AiProviderType.OPENROUTER,
                AiProviderType.CUSTOM_COMPAT -> {
                    val key = secretVault.getApiKey(provider)
                        ?: return Result.failure(IllegalStateException("No API key saved for ${provider.displayName}. Add one in Profile → Settings."))
                    val base = when (provider) {
                        AiProviderType.OPENAI -> "https://api.openai.com/v1/"
                        AiProviderType.OPENROUTER -> "https://openrouter.ai/api/v1/"
                        else -> settings.customApiBaseUrl.ifBlank { "https://api.openai.com/v1/" }
                    }
                    val model = settings.customApiModel.ifBlank { "gpt-4o-mini" }
                    val raw = callOpenAiCompatible(base, model, key, systemPrompt, userMessage)
                    val (main, note) = splitNote(raw)
                    Result.success(TutorReply(main, note, provider.displayName))
                }
                AiProviderType.ANTHROPIC -> {
                    val key = secretVault.getApiKey(provider)
                        ?: return Result.failure(IllegalStateException("No API key saved for Anthropic Claude. Add one in Profile → Settings."))
                    val model = settings.customApiModel.ifBlank { "claude-3-5-haiku-latest" }
                    val raw = callAnthropic(model, key, systemPrompt, userMessage)
                    val (main, note) = splitNote(raw)
                    Result.success(TutorReply(main, note, provider.displayName))
                }
                AiProviderType.OFFLINE_RULES -> Result.success(
                    evaluateOfflineConversation(userMessage, scenario, level, supportLanguage)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI tutor timed out", e)
            Result.failure(IllegalStateException("AI tutor timed out. Check connection or switch to Offline Rule Tutor."))
        } catch (e: Exception) {
            Log.e(TAG, "AI tutor request failed", e)
            Result.failure(e)
        }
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
        if (settings.preferredAiProvider == AiProviderType.OFFLINE_RULES || settings.offlineModeOnly || !isOnline) {
            return Result.success(deterministic)
        }
        if (settings.preferredAiProvider == AiProviderType.LOCAL_GGUF) {
            return Result.success(
                deterministic.copy(
                    feedback = deterministic.feedback + "\n\n(Local GGUF native runtime not bundled — showing deterministic offline check.)"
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

    private suspend fun callOpenAiCompatible(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userMessage: String,
    ): String = withContext(Dispatchers.IO) {
        val url = (if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/") + "chat/completions"
        val body = JSONObject().apply {
            put("model", model)
            put(
                "messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userMessage))
                }
            )
        }.toString()
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${raw.take(200)}")
            }
            val json = JSONObject(raw)
            json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }

    private suspend fun callAnthropic(
        model: String,
        apiKey: String,
        systemPrompt: String,
        userMessage: String,
    ): String = withContext(Dispatchers.IO) {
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
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${raw.take(200)}")
            }
            val json = JSONObject(raw)
            json.getJSONArray("content").getJSONObject(0).getString("text")
        }
    }

    private fun evaluateOfflineConversation(
        userMessage: String,
        scenario: String,
        level: CefrLevel,
        supportLanguage: SupportLanguage,
    ): TutorReply {
        val check = DeterministicGermanChecker.evaluate(userMessage, level, supportLanguage)
        val promptReply = when (scenario) {
            "Ordering Food" -> "Sehr gern! Möchten Sie noch etwas trinken, zum Beispiel Wasser oder Kaffee?"
            "Hotel Reservation" -> "Vielen Dank. Für wie viele Nächte möchten Sie das Zimmer reservieren?"
            "Job Interview" -> "Interessant! Warum möchten Sie besonders in unserem Team arbeiten?"
            "Asking Directions" -> "Gehen Sie hier geradeaus und dann an der nächsten Straße links."
            else -> "Danke für deine Nachricht! Erzähl mir noch ein bisschen mehr auf Deutsch."
        }
        val modeNote = when (supportLanguage) {
            SupportLanguage.EN -> "Offline Rule Tutor (no LLM): ${check.feedback}"
            SupportLanguage.AZ -> "Oflayn Qayda Müəllimi (LLM olmadan): ${check.feedback}"
            SupportLanguage.TR -> "Çevrimdışı Kural Öğretmeni (LLM olmadan): ${check.feedback}"
        }
        return TutorReply(
            text = promptReply,
            correctionNote = modeNote,
            providerUsed = "Offline Rule Tutor",
        )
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
