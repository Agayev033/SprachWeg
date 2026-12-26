package com.example.data.extras

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class LingqWordState(val code: Int) {
    NEW(0),
    LEARNING(1),
    KNOWN(2);

    fun next(): LingqWordState = when (this) {
        NEW -> LEARNING
        LEARNING -> KNOWN
        KNOWN -> NEW
    }

    companion object {
        fun fromCode(code: Int): LingqWordState = entries.firstOrNull { it.code == code } ?: NEW
    }
}

data class CorrectionJournalEntry(
    val id: String,
    val scenarioTitle: String,
    val incomingPrompt: String,
    val learnerReply: String,
    val nativeSuggested: String,
    val note: String,
    val timestampMs: Long,
)

enum class DiffTokenKind { MATCH, REMOVE, ADD }

data class DiffWordToken(
    val text: String,
    val kind: DiffTokenKind,
)

object PolyglotExtrasStore {
    private const val PREFS = "sprachweg_polyglot_extras"
    private const val KEY_WORD_STATES = "lingq_word_states_json"
    private const val KEY_JOURNAL = "correction_journal_json"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun normalizeToken(raw: String): String =
        raw.trim().lowercase(Locale.GERMAN)
            .replace(Regex("^[^a-zäöüß]+|[^a-zäöüß]+$"), "")

    fun loadWordStates(prefs: SharedPreferences): Map<String, LingqWordState> {
        val raw = prefs.getString(KEY_WORD_STATES, "{}").orEmpty()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, LingqWordState.fromCode(obj.optInt(k, 0)))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveWordStates(prefs: SharedPreferences, states: Map<String, LingqWordState>) {
        val obj = JSONObject()
        states.forEach { (k, v) ->
            if (v != LingqWordState.NEW) obj.put(k, v.code)
        }
        prefs.edit().putString(KEY_WORD_STATES, obj.toString()).apply()
    }

    fun loadJournal(prefs: SharedPreferences): List<CorrectionJournalEntry> {
        val raw = prefs.getString(KEY_JOURNAL, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CorrectionJournalEntry(
                    id = o.optString("id"),
                    scenarioTitle = o.optString("scenarioTitle"),
                    incomingPrompt = o.optString("incomingPrompt"),
                    learnerReply = o.optString("learnerReply"),
                    nativeSuggested = o.optString("nativeSuggested"),
                    note = o.optString("note"),
                    timestampMs = o.optLong("timestampMs", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveJournal(prefs: SharedPreferences, entries: List<CorrectionJournalEntry>) {
        val arr = JSONArray()
        entries.take(80).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("scenarioTitle", e.scenarioTitle)
                    put("incomingPrompt", e.incomingPrompt)
                    put("learnerReply", e.learnerReply)
                    put("nativeSuggested", e.nativeSuggested)
                    put("note", e.note)
                    put("timestampMs", e.timestampMs)
                }
            )
        }
        prefs.edit().putString(KEY_JOURNAL, arr.toString()).apply()
    }

    /**
     * Produces inline word-level diff tokens (LCS-based) for red/green correction display.
     */
    fun buildInlineWordDiff(learnerText: String, targetText: String): List<DiffWordToken> {
        val a = learnerText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val b = targetText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (a.isEmpty()) return b.map { DiffWordToken(it, DiffTokenKind.ADD) }
        if (b.isEmpty()) return a.map { DiffWordToken(it, DiffTokenKind.REMOVE) }

        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i].equals(b[j], ignoreCase = false)) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }
        val out = mutableListOf<DiffWordToken>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[i].equals(b[j], ignoreCase = false) -> {
                    out += DiffWordToken(b[j], DiffTokenKind.MATCH)
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    out += DiffWordToken(a[i], DiffTokenKind.REMOVE)
                    i++
                }
                else -> {
                    out += DiffWordToken(b[j], DiffTokenKind.ADD)
                    j++
                }
            }
        }
        while (i < n) {
            out += DiffWordToken(a[i++], DiffTokenKind.REMOVE)
        }
        while (j < m) {
            out += DiffWordToken(b[j++], DiffTokenKind.ADD)
        }
        return out
    }

    /**
     * Buckets due card timestamps into [days] daily slots (index 0 = due now / today).
     */
    fun computeForecastBuckets(
        nextReviewTimestamps: List<Long>,
        nowMs: Long,
        days: Int = 30,
    ): List<Int> {
        val buckets = IntArray(days.coerceAtLeast(1))
        val dayMs = 86_400_000L
        nextReviewTimestamps.forEach { ts ->
            val diffDays = if (ts <= nowMs) 0 else ((ts - nowMs) / dayMs).toInt()
            if (diffDays in 0 until buckets.size) {
                buckets[diffDays] += 1
            }
        }
        return buckets.toList()
    }
}
