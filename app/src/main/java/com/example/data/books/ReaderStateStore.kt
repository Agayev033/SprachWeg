package com.example.data.books

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class ReadingListStatus(val key: String, val label: String) {
    NONE("none", "Unlisted"),
    WANT_TO_READ("want", "Want to Read"),
    READING("reading", "Reading"),
    FINISHED("finished", "Finished"),
    ;

    companion object {
        fun fromKey(key: String): ReadingListStatus = entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class ReaderThemePreset(val key: String, val label: String) {
    SYSTEM("system", "App"),
    SEPIA("sepia", "Sepia"),
    NIGHT("night", "Night"),
    BLACK("black", "Pure Black"),
    ;

    companion object {
        fun fromKey(key: String): ReaderThemePreset = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class BookHighlight(
    val id: String,
    val bookId: String,
    val pageIndex: Int,
    val quote: String,
    val note: String,
    val createdAtMs: Long,
)

data class BookReadingStats(
    val status: ReadingListStatus = ReadingListStatus.NONE,
    val pagesRead: Int = 0,
    val totalPages: Int = 0,
    val wordsSaved: Int = 0,
    val readingSeconds: Int = 0,
    val wordsReadEstimate: Int = 0,
) {
    val wpm: Int
        get() = if (readingSeconds >= 20 && wordsReadEstimate > 0) {
            ((wordsReadEstimate.toDouble() / readingSeconds) * 60.0).toInt().coerceIn(20, 600)
        } else 0
}

data class CustomOpdsFeed(
    val id: String,
    val name: String,
    val url: String,
)

data class TocEntry(
    val title: String,
    val pageIndex: Int,
)

object ReaderStateStore {

    fun loadHighlights(prefs: SharedPreferences, bookId: String): List<BookHighlight> {
        val raw = prefs.getString("highlights_$bookId", "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                BookHighlight(
                    id = o.optString("id"),
                    bookId = bookId,
                    pageIndex = o.optInt("pageIndex", 0),
                    quote = o.optString("quote"),
                    note = o.optString("note"),
                    createdAtMs = o.optLong("createdAtMs", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveHighlights(prefs: SharedPreferences, bookId: String, items: List<BookHighlight>) {
        val arr = JSONArray()
        items.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("pageIndex", h.pageIndex)
                    put("quote", h.quote)
                    put("note", h.note)
                    put("createdAtMs", h.createdAtMs)
                }
            )
        }
        prefs.edit().putString("highlights_$bookId", arr.toString()).apply()
    }

    fun loadStats(prefs: SharedPreferences, bookId: String): BookReadingStats {
        val raw = prefs.getString("stats_$bookId", "").orEmpty()
        if (raw.isBlank()) return BookReadingStats()
        return runCatching {
            val o = JSONObject(raw)
            BookReadingStats(
                status = ReadingListStatus.fromKey(o.optString("status", "none")),
                pagesRead = o.optInt("pagesRead", 0),
                totalPages = o.optInt("totalPages", 0),
                wordsSaved = o.optInt("wordsSaved", 0),
                readingSeconds = o.optInt("readingSeconds", 0),
                wordsReadEstimate = o.optInt("wordsReadEstimate", 0),
            )
        }.getOrDefault(BookReadingStats())
    }

    fun saveStats(prefs: SharedPreferences, bookId: String, stats: BookReadingStats) {
        val obj = JSONObject().apply {
            put("status", stats.status.key)
            put("pagesRead", stats.pagesRead)
            put("totalPages", stats.totalPages)
            put("wordsSaved", stats.wordsSaved)
            put("readingSeconds", stats.readingSeconds)
            put("wordsReadEstimate", stats.wordsReadEstimate)
        }
        prefs.edit().putString("stats_$bookId", obj.toString()).apply()
    }

    fun loadCustomOpdsFeeds(prefs: SharedPreferences): List<CustomOpdsFeed> {
        val raw = prefs.getString("custom_opds_feeds", "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = o.optString("url").trim()
                if (url.isBlank()) return@mapNotNull null
                CustomOpdsFeed(
                    id = o.optString("id", "opds_$i"),
                    name = o.optString("name", url),
                    url = url,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomOpdsFeeds(prefs: SharedPreferences, feeds: List<CustomOpdsFeed>) {
        val arr = JSONArray()
        feeds.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("url", f.url)
                }
            )
        }
        prefs.edit().putString("custom_opds_feeds", arr.toString()).apply()
    }

    fun extractTableOfContents(pages: List<List<String>>): List<TocEntry> {
        val headingRegex = Regex(
            """^(?:Kapitel|Chapter|Teil|Buch|Akt|Szene|Abschnitt|Vorwort|Einleitung|Erster?|Zweiter?|Dritter?|Vierter?|Fünfter?)\b.{0,60}$|^[IVXLCDM]{1,5}\.?\s+.{0,40}$""",
            RegexOption.IGNORE_CASE,
        )
        val entries = mutableListOf<TocEntry>()
        pages.forEachIndexed { pageIdx, paragraphs ->
            paragraphs.forEach { para ->
                val firstLine = para.trim().take(80)
                val wordCount = firstLine.split(Regex("\\s+")).size
                if (wordCount in 1..10 && headingRegex.matches(firstLine)) {
                    if (entries.lastOrNull()?.pageIndex != pageIdx || entries.lastOrNull()?.title != firstLine) {
                        entries.add(TocEntry(firstLine, pageIdx))
                    }
                }
            }
        }
        return entries.take(60)
    }

    fun searchInsidePages(pages: List<List<String>>, query: String): List<Pair<Int, String>> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val matches = mutableListOf<Pair<Int, String>>()
        pages.forEachIndexed { pageIdx, paragraphs ->
            val hit = paragraphs.firstOrNull { it.contains(q, ignoreCase = true) }
            if (hit != null) {
                matches.add(pageIdx to hit.take(120))
            }
        }
        return matches.take(40)
    }

    suspend fun fetchCustomOpdsBooks(feedUrl: String, fallbackLevel: String = "B2"): Result<List<GermanBook>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeUrl = feedUrl.trim()
                require(safeUrl.startsWith("https://") || safeUrl.startsWith("http://")) {
                    "Enter a valid http:// or https:// OPDS feed URL."
                }
                val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 12_000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "SprachWeg-Android/1.0")
                }
                val xml = try {
                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                val gutenberg = BookLibraryRepository.parseGutenbergOpdsXml(xml, fallbackLevel)
                if (gutenberg.isNotEmpty()) return@runCatching gutenberg
                parseGenericOpdsXml(xml, safeUrl, fallbackLevel)
            }
        }

    fun parseGenericOpdsXml(rawXml: String, baseUrl: String, fallbackLevel: String = "B2"): List<GermanBook> {
        val entryRegex = Regex("<entry>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val authorRegex = Regex("""<author>.*?<name[^>]*>(.*?)</name>.*?</author>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val summaryRegex = Regex("""<(?:summary|content)[^>]*>(.*?)</(?:summary|content)>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val linkRegex = Regex("""<link\b[^>]*href\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)

        val out = mutableListOf<GermanBook>()
        for ((idx, m) in entryRegex.findAll(rawXml).withIndex()) {
            val block = m.groupValues[1]
            val title = LocalBookParser.decodeHtmlEntities(titleRegex.find(block)?.groupValues?.get(1).orEmpty()).trim()
            if (title.isBlank()) continue
            val author = LocalBookParser.decodeHtmlEntities(authorRegex.find(block)?.groupValues?.get(1).orEmpty()).trim().ifBlank { "OPDS Author" }
            val summary = LocalBookParser.stripHtmlToPlainText(summaryRegex.find(block)?.groupValues?.get(1).orEmpty()).take(140)
            val links = linkRegex.findAll(block).map { it.value to it.groupValues[1] }.toList()
            val dlHref = links.firstOrNull { (tag, href) ->
                val l = tag.lowercase() + " " + href.lowercase()
                l.contains("text/plain") || href.lowercase().endsWith(".txt")
            }?.second.orEmpty()
            val resolvedDl = if (dlHref.startsWith("http")) dlHref else if (dlHref.isNotBlank()) runCatching { URL(URL(baseUrl), dlHref).toString() }.getOrDefault("") else ""
            val est = GermanCefrEstimator.estimateFromMetadata(null, title, author, summary, fallbackLevel)

            out.add(
                GermanBook(
                    id = "opds_${baseUrl.hashCode()}_$idx",
                    title = title,
                    author = author,
                    cefrLevel = est.level,
                    tierOrder = SeedGermanBooks.tierOrderOf(est.level),
                    summaryEn = summary.ifBlank { "Custom OPDS entry" },
                    summaryAz = summary.ifBlank { "OPDS kataloq yazısı" },
                    summaryTr = summary.ifBlank { "Özel OPDS kaydı" },
                    sourceLabel = "Custom OPDS Feed",
                    downloadUrl = resolvedDl,
                    wordCountHint = "OPDS",
                    isBundled = false,
                    levelSource = est.source,
                )
            )
        }
        return out
    }
}
