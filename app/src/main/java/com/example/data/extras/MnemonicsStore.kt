package com.example.data.extras

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class MnemonicNoteItem(
    val id: String,
    val germanWord: String,
    val article: String,
    val trickNote: String,
)

object MnemonicsStore {
    private const val PREFS = "sprachweg_mnemonics"
    private const val KEY_LIST = "mnemonics_json"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadAll(prefs: SharedPreferences): List<MnemonicNoteItem> {
        val raw = prefs.getString(KEY_LIST, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MnemonicNoteItem(
                    id = o.optString("id"),
                    germanWord = o.optString("germanWord"),
                    article = o.optString("article"),
                    trickNote = o.optString("trickNote"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAll(prefs: SharedPreferences, items: List<MnemonicNoteItem>) {
        val arr = JSONArray()
        items.take(150).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("germanWord", m.germanWord)
                    put("article", m.article)
                    put("trickNote", m.trickNote)
                }
            )
        }
        prefs.edit().putString(KEY_LIST, arr.toString()).apply()
    }
}
