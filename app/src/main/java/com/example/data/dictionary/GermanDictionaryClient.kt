package com.example.data.dictionary

import com.example.data.books.LocalBookParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WiktionaryEntry(
    val word: String,
    val partOfSpeech: String,
    val definitions: List<String>,
    val examples: List<String>,
    val genderHint: String = "",
)

object GermanDictionaryClient {

    suspend fun lookupGermanWord(rawWord: String): Result<WiktionaryEntry> = withContext(Dispatchers.IO) {
        val cleaned = rawWord.trim(' ', ',', '.', '!', '?', ';', ':', '"', '„', '“', '(', ')', '«', '»', '—', '–')
        if (cleaned.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty word."))

        // German nouns are capitalized on Wiktionary; try exact form, then lowercase, then capitalized.
        val candidates = listOf(
            cleaned,
            cleaned.lowercase(),
            cleaned.replaceFirstChar { it.uppercase() },
        ).distinct()

        for (candidate in candidates) {
            val encoded = URLEncoder.encode(candidate, "UTF-8").replace("+", "%20")
            val endpoint = "https://en.wiktionary.org/api/rest_v1/page/definition/$encoded"
            val result = runCatching {
                val json = httpGet(endpoint)
                parseWiktionaryJson(candidate, json)
            }.getOrNull()
            if (result != null) return@withContext Result.success(result)
        }
        Result.failure(NoSuchElementException("No Wiktionary entry found for '$cleaned'."))
    }

    fun parseWiktionaryJson(word: String, rawJson: String): WiktionaryEntry? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val deArray = root.optJSONArray("de") ?: return null
        if (deArray.length() == 0) return null

        val firstBlock = deArray.optJSONObject(0) ?: return null
        val pos = firstBlock.optString("partOfSpeech", "German word").ifBlank { "German word" }
        val defs = mutableListOf<String>()
        val examples = mutableListOf<String>()
        var genderHint = ""

        for (b in 0 until deArray.length()) {
            val block = deArray.optJSONObject(b) ?: continue
            val dArr = block.optJSONArray("definitions") ?: continue
            for (i in 0 until dArr.length()) {
                val dObj = dArr.optJSONObject(i) ?: continue
                val rawDef = dObj.optString("definition")
                val plainDef = LocalBookParser.stripHtmlToPlainText(rawDef)
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                if (plainDef.isNotBlank() && defs.size < 4) {
                    defs.add(plainDef)
                    if (genderHint.isBlank()) {
                        val lower = plainDef.lowercase()
                        genderHint = when {
                            "(masculine" in lower || "masculine noun" in lower -> "der"
                            "(feminine" in lower || "feminine noun" in lower -> "die"
                            "(neuter" in lower || "neuter noun" in lower -> "das"
                            else -> ""
                        }
                    }
                }
                val exArr = dObj.optJSONArray("examples")
                if (exArr != null) {
                    for (j in 0 until exArr.length()) {
                        val ex = LocalBookParser.stripHtmlToPlainText(exArr.optString(j))
                            .replace(Regex("""\s+"""), " ")
                            .trim()
                        if (ex.isNotBlank() && examples.size < 2) examples.add(ex)
                    }
                }
            }
        }
        if (defs.isEmpty()) return null
        return WiktionaryEntry(
            word = word,
            partOfSpeech = pos,
            definitions = defs,
            examples = examples,
            genderHint = genderHint,
        )
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9_000
            readTimeout = 9_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "SprachWeg-Android/1.0 (German Learning Dictionary)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) {
                error("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
