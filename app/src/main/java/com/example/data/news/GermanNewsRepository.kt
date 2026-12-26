package com.example.data.news

import com.example.data.books.GermanCefrEstimator
import com.example.data.books.LocalBookParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

enum class NewsFeedSource(
    val id: String,
    val label: String,
    val feedUrl: String,
    val defaultLevel: String,
) {
    DW_SLOW("dw_slow", "DW Langsam (B2)", "https://rss.dw.com/xml/DKpodcast_lgn_de", "B2"),
    TAGESSCHAU("tagesschau", "Tagesschau", "https://www.tagesschau.de/infoservices/alle-meldungen-100~rss2.xml", "B2"),
    DW_ALL("dw_all", "DW Deutsch", "https://rss.dw.com/rdf/rss-de-all", "C1"),
}

data class NewsArticleItem(
    val id: String,
    val sourceId: String,
    val sourceLabel: String,
    val title: String,
    val summary: String,
    val link: String,
    val pubDate: String,
    val cefrLevel: String,
    val audioUrl: String = "",
)

object GermanNewsRepository {

    suspend fun fetchFeed(source: NewsFeedSource): Result<List<NewsArticleItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val xml = httpGetXml(source.feedUrl)
            parseRssOrRdfXml(xml, source)
        }
    }

    fun parseRssOrRdfXml(rawXml: String, source: NewsFeedSource): List<NewsArticleItem> {
        if (rawXml.isBlank()) return emptyList()
        val itemRegex = Regex("""<item\b[^>]*>(.*?)</item>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val descRegex = Regex("""<description[^>]*>(.*?)</description>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val linkRegex = Regex("""<link[^>]*>(.*?)</link>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val dateRegex = Regex("""<(?:pubDate|dc:date)[^>]*>(.*?)</(?:pubDate|dc:date)>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val enclosureRegex = Regex("""<enclosure\b[^>]*\burl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

        fun cleanTag(raw: String): String {
            val unCdata = raw.trim()
                .removePrefix("<![CDATA[").removeSuffix("]]>")
                .trim()
            return LocalBookParser.stripHtmlToPlainText(unCdata)
        }

        val items = mutableListOf<NewsArticleItem>()
        for ((idx, m) in itemRegex.findAll(rawXml).withIndex()) {
            if (items.size >= 25) break
            val block = m.groupValues[1]
            val title = cleanTag(titleRegex.find(block)?.groupValues?.get(1).orEmpty())
            if (title.isBlank()) continue
            val desc = cleanTag(descRegex.find(block)?.groupValues?.get(1).orEmpty())
            val link = cleanTag(linkRegex.find(block)?.groupValues?.get(1).orEmpty())
            val date = cleanTag(dateRegex.find(block)?.groupValues?.get(1).orEmpty()).take(22)
            val audioUrl = enclosureRegex.find(block)?.groupValues?.get(1).orEmpty()

            val cefr = if (source == NewsFeedSource.DW_SLOW) {
                "B2"
            } else if (desc.length >= 160) {
                GermanCefrEstimator.estimateFromText(desc).level
            } else {
                source.defaultLevel
            }

            items.add(
                NewsArticleItem(
                    id = "${source.id}_${idx}_${title.hashCode()}",
                    sourceId = source.id,
                    sourceLabel = source.label,
                    title = title,
                    summary = desc.ifBlank { "Tap to read aloud or open the full article." },
                    link = link,
                    pubDate = date,
                    cefrLevel = cefr,
                    audioUrl = audioUrl,
                )
            )
        }
        return items
    }

    private fun httpGetXml(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "SprachWeg-Android/1.0 (German News Reader)")
            setRequestProperty("Accept", "application/rss+xml, application/rdf+xml, application/xml, text/xml")
        }
        try {
            if (conn.responseCode !in 200..299) {
                error("Server returned HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
