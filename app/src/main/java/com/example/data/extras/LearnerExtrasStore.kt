package com.example.data.extras

import android.content.Context
import android.content.SharedPreferences
import com.example.core.SprachWegWidgetProvider
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MistakeEntry(
    val id: String,
    val source: String, // "Article Game", "Sentence Builder", "Numbers & Time", etc.
    val prompt: String,
    val wrongAnswer: String,
    val correctAnswer: String,
    val tip: String,
    val createdAtMs: Long,
    val mastered: Boolean = false,
)

data class CustomDeckCard(
    val id: String,
    val german: String,
    val article: String,
    val meaning: String,
    val exampleDe: String,
)

data class CustomFlashcardDeck(
    val id: String,
    val name: String,
    val description: String,
    val cards: List<CustomDeckCard>,
)

data class StreakFreezeState(
    val enabled: Boolean = true,
    val freezesRemaining: Int = 1,
    val lastRefillWeekKey: String = "",
    val lastUsedDateIso: String = "",
)

data class WidgetSnapshot(
    val germanWord: String,
    val article: String,
    val meaning: String,
    val streakDays: Int,
    val dueCards: Int,
)

object LearnerExtrasStore {
    const val PREFS_NAME = "sprachweg_extras"

    private const val KEY_MISTAKES = "mistake_notebook_json"
    private const val KEY_DECKS = "custom_decks_json"
    private const val KEY_STREAK_FREEZE = "streak_freeze_json"
    private const val KEY_WIDGET = "widget_snapshot_json"
    private const val KEY_AUDIOBOOK_BMS = "audiobook_bookmarks_json"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Mistake Notebook ---
    fun loadMistakes(prefs: SharedPreferences): List<MistakeEntry> {
        val raw = prefs.getString(KEY_MISTAKES, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MistakeEntry(
                    id = o.optString("id"),
                    source = o.optString("source"),
                    prompt = o.optString("prompt"),
                    wrongAnswer = o.optString("wrongAnswer"),
                    correctAnswer = o.optString("correctAnswer"),
                    tip = o.optString("tip"),
                    createdAtMs = o.optLong("createdAtMs", 0L),
                    mastered = o.optBoolean("mastered", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMistakes(prefs: SharedPreferences, items: List<MistakeEntry>) {
        val arr = JSONArray()
        items.take(200).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("source", m.source)
                    put("prompt", m.prompt)
                    put("wrongAnswer", m.wrongAnswer)
                    put("correctAnswer", m.correctAnswer)
                    put("tip", m.tip)
                    put("createdAtMs", m.createdAtMs)
                    put("mastered", m.mastered)
                }
            )
        }
        prefs.edit().putString(KEY_MISTAKES, arr.toString()).apply()
    }

    fun recordMistake(
        prefs: SharedPreferences,
        source: String,
        prompt: String,
        wrongAnswer: String,
        correctAnswer: String,
        tip: String,
    ) {
        val existing = loadMistakes(prefs).toMutableList()
        val dedupeKey = "$source|$prompt|$correctAnswer".lowercase(Locale.ROOT)
        existing.removeAll { "${it.source}|${it.prompt}|${it.correctAnswer}".lowercase(Locale.ROOT) == dedupeKey }
        existing.add(
            0,
            MistakeEntry(
                id = "mk_${System.currentTimeMillis()}_${existing.size}",
                source = source,
                prompt = prompt,
                wrongAnswer = wrongAnswer,
                correctAnswer = correctAnswer,
                tip = tip,
                createdAtMs = System.currentTimeMillis(),
                mastered = false,
            )
        )
        saveMistakes(prefs, existing)
    }

    // --- Custom Flashcard Decks ---
    fun loadDecks(prefs: SharedPreferences): List<CustomFlashcardDeck> {
        val raw = prefs.getString(KEY_DECKS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cardsArr = o.optJSONArray("cards") ?: JSONArray()
                val cards = (0 until cardsArr.length()).mapNotNull { j ->
                    val c = cardsArr.optJSONObject(j) ?: return@mapNotNull null
                    CustomDeckCard(
                        id = c.optString("id"),
                        german = c.optString("german"),
                        article = c.optString("article"),
                        meaning = c.optString("meaning"),
                        exampleDe = c.optString("exampleDe"),
                    )
                }
                CustomFlashcardDeck(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    description = o.optString("description"),
                    cards = cards,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDecks(prefs: SharedPreferences, decks: List<CustomFlashcardDeck>) {
        val arr = JSONArray()
        decks.forEach { d ->
            val cArr = JSONArray()
            d.cards.forEach { c ->
                cArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("german", c.german)
                        put("article", c.article)
                        put("meaning", c.meaning)
                        put("exampleDe", c.exampleDe)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("name", d.name)
                    put("description", d.description)
                    put("cards", cArr)
                }
            )
        }
        prefs.edit().putString(KEY_DECKS, arr.toString()).apply()
    }

    fun exportDeckToCsv(deck: CustomFlashcardDeck): String = buildString {
        appendLine("article,german,meaning,exampleDe")
        deck.cards.forEach { c ->
            fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
            appendLine("${esc(c.article)},${esc(c.german)},${esc(c.meaning)},${esc(c.exampleDe)}")
        }
    }

    fun parseCsvToCards(rawCsv: String): List<CustomDeckCard> {
        val lines = rawCsv.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val dataLines = if (lines.first().lowercase(Locale.ROOT).startsWith("article,") || lines.first().lowercase(Locale.ROOT).startsWith("german,")) {
            lines.drop(1)
        } else lines

        return dataLines.mapIndexedNotNull { idx, line ->
            val cols = parseCsvLine(line)
            if (cols.size < 2) return@mapIndexedNotNull null
            val (article, german, meaning, example) = if (cols.size >= 4) {
                listOf(cols[0], cols[1], cols[2], cols[3])
            } else if (cols.size == 3) {
                listOf(cols[0], cols[1], cols[2], "")
            } else {
                listOf("", cols[0], cols[1], "")
            }
            if (german.isBlank()) return@mapIndexedNotNull null
            CustomDeckCard(
                id = "cc_${System.currentTimeMillis()}_$idx",
                german = german.trim(),
                article = article.trim(),
                meaning = meaning.trim(),
                exampleDe = example.trim(),
            )
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString())
        return out
    }

    // --- Weekly Streak Freeze ---
    private fun currentWeekKey(): String = SimpleDateFormat("YYYY-'W'ww", Locale.US).format(Date())
    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun loadStreakFreeze(prefs: SharedPreferences): StreakFreezeState {
        val week = currentWeekKey()
        val raw = prefs.getString(KEY_STREAK_FREEZE, "").orEmpty()
        val parsed = if (raw.isBlank()) StreakFreezeState(lastRefillWeekKey = week) else runCatching {
            val o = JSONObject(raw)
            StreakFreezeState(
                enabled = o.optBoolean("enabled", true),
                freezesRemaining = o.optInt("freezesRemaining", 1),
                lastRefillWeekKey = o.optString("lastRefillWeekKey", week),
                lastUsedDateIso = o.optString("lastUsedDateIso", ""),
            )
        }.getOrDefault(StreakFreezeState(lastRefillWeekKey = week))

        return if (parsed.lastRefillWeekKey != week) {
            val refilled = parsed.copy(freezesRemaining = 1, lastRefillWeekKey = week)
            saveStreakFreeze(prefs, refilled)
            refilled
        } else parsed
    }

    fun saveStreakFreeze(prefs: SharedPreferences, state: StreakFreezeState) {
        val obj = JSONObject().apply {
            put("enabled", state.enabled)
            put("freezesRemaining", state.freezesRemaining)
            put("lastRefillWeekKey", state.lastRefillWeekKey)
            put("lastUsedDateIso", state.lastUsedDateIso)
        }
        prefs.edit().putString(KEY_STREAK_FREEZE, obj.toString()).apply()
    }

    fun useStreakFreezeToday(prefs: SharedPreferences): StreakFreezeState {
        val cur = loadStreakFreeze(prefs)
        if (!cur.enabled || cur.freezesRemaining <= 0) return cur
        val updated = cur.copy(freezesRemaining = cur.freezesRemaining - 1, lastUsedDateIso = todayIso())
        saveStreakFreeze(prefs, updated)
        return updated
    }

    // --- Audiobook Bookmarks ---
    fun loadAudiobookBookmarks(prefs: SharedPreferences): Set<String> {
        val raw = prefs.getString(KEY_AUDIOBOOK_BMS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        }.getOrDefault(emptySet())
    }

    fun saveAudiobookBookmarks(prefs: SharedPreferences, ids: Set<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString(KEY_AUDIOBOOK_BMS, arr.toString()).apply()
    }

    // --- Home-Screen Widget Snapshot ---
    fun saveWidgetSnapshot(context: Context, snapshot: WidgetSnapshot) {
        val obj = JSONObject().apply {
            put("germanWord", snapshot.germanWord)
            put("article", snapshot.article)
            put("meaning", snapshot.meaning)
            put("streakDays", snapshot.streakDays)
            put("dueCards", snapshot.dueCards)
        }
        prefs(context).edit().putString(KEY_WIDGET, obj.toString()).apply()
        SprachWegWidgetProvider.refreshAll(context)
    }

    fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
        val raw = prefs(context).getString(KEY_WIDGET, "").orEmpty()
        if (raw.isBlank()) {
            return WidgetSnapshot(
                germanWord = "Fernweh",
                article = "das",
                meaning = "wanderlust / longing for distant places",
                streakDays = 0,
                dueCards = 0,
            )
        }
        return runCatching {
            val o = JSONObject(raw)
            WidgetSnapshot(
                germanWord = o.optString("germanWord", "Fernweh"),
                article = o.optString("article", "das"),
                meaning = o.optString("meaning", "wanderlust"),
                streakDays = o.optInt("streakDays", 0),
                dueCards = o.optInt("dueCards", 0),
            )
        }.getOrDefault(WidgetSnapshot("Fernweh", "das", "wanderlust", 0, 0))
    }
}
