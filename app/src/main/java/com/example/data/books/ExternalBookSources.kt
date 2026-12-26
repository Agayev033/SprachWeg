package com.example.data.books

import org.json.JSONObject
import java.net.URLEncoder

enum class BookSearchSource(
    val id: String,
    val label: String,
    val wikiHost: String = "",
    val wikiLevel: String = "",
) {
    ALL("all", "All Sources"),
    GUTENBERG("gutenberg", "Gutenberg"),
    ARCHIVE("archive", "Internet Archive"),
    OPEN_LIBRARY("openlibrary", "Open Library"),
    SPRACHWEG("sprachweg", "SprachWeg GitHub"),
    WIKISOURCE("wikisource", "Wikisource"),
    KLEXIKON("klexikon", "Klexikon", "klexikon.zum.de", "A2"),
    MINIKLEXIKON("miniklexikon", "MiniKlexikon", "miniklexikon.zum.de", "A1"),
    WIKIVOYAGE("wikivoyage", "Wikivoyage", "de.wikivoyage.org", "B1"),
    WIKIBOOKS("wikibooks", "Wikibooks", "de.wikibooks.org", "B2"),
}

object ExternalBookSources {

    fun parseInternetArchiveJson(rawJson: String, fallbackLevel: String = "B2"): List<GermanBook> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val list = mutableListOf<GermanBook>()

        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier").trim()
            if (identifier.isBlank()) continue
            val title = doc.optString("title").trim()
            if (title.isBlank()) continue

            val creatorRaw = doc.opt("creator")
            val author = when (creatorRaw) {
                is org.json.JSONArray -> (0 until creatorRaw.length())
                    .mapNotNull { creatorRaw.optString(it).takeIf(String::isNotBlank) }
                    .joinToString(", ")
                is String -> creatorRaw
                else -> ""
            }.ifBlank { "Unknown Author" }

            val downloads = doc.optInt("downloads", 0)
            val estimate = GermanCefrEstimator.estimateFromMetadata(
                gutenbergId = null,
                title = title,
                author = author,
                fallbackLevel = fallbackLevel,
            )

            list.add(
                GermanBook(
                    id = "ia_${identifier.replace(Regex("[^a-zA-Z0-9._-]"), "_")}",
                    title = title,
                    author = author,
                    cefrLevel = estimate.level,
                    tierOrder = SeedGermanBooks.tierOrderOf(estimate.level),
                    summaryEn = "${estimate.note} · Internet Archive" + if (downloads > 0) " ($downloads views)" else "",
                    summaryAz = "${estimate.note} · Internet Archive" + if (downloads > 0) " ($downloads baxış)" else "",
                    summaryTr = "${estimate.note} · Internet Archive" + if (downloads > 0) " ($downloads görüntüleme)" else "",
                    sourceLabel = "Internet Archive (Public Domain)",
                    downloadUrl = "ia_resolve://$identifier",
                    coverUrl = "https://archive.org/services/img/$identifier",
                    wordCountHint = if (downloads > 0) "$downloads reads" else "Archive.org",
                    isBundled = false,
                    levelSource = estimate.source,
                )
            )
        }
        return list
    }

    fun pickBestInternetArchiveTxtUrl(identifier: String, metadataFilesJson: String): String? {
        val root = runCatching { JSONObject(metadataFilesJson) }.getOrNull() ?: return null
        val files = root.optJSONArray("result") ?: return null
        val txtCandidates = mutableListOf<String>()

        for (i in 0 until files.length()) {
            val f = files.optJSONObject(i) ?: continue
            val name = f.optString("name").trim()
            if (name.isBlank()) continue
            val lower = name.lowercase()
            if (lower.endsWith(".txt") && !lower.endsWith("_meta.txt") && !lower.contains(".zip_meta")) {
                txtCandidates.add(name)
            }
        }
        val best = txtCandidates.firstOrNull { !it.lowercase().endsWith("_djvu.txt") && it.contains("-8") }
            ?: txtCandidates.firstOrNull { !it.lowercase().endsWith("_djvu.txt") }
            ?: txtCandidates.firstOrNull { it.lowercase().endsWith("_djvu.txt") }
            ?: return null

        val encodedName = best.split("/").joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
        return "https://archive.org/download/$identifier/$encodedName"
    }

    fun parseOpenLibraryJson(rawJson: String, fallbackLevel: String = "B2"): List<GermanBook> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val docs = root.optJSONArray("docs") ?: return emptyList()
        val list = mutableListOf<GermanBook>()

        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val access = doc.optString("ebook_access").lowercase()
            if (access != "public") continue
            val iaArr = doc.optJSONArray("ia") ?: continue
            val iaId = (0 until iaArr.length())
                .map { iaArr.optString(it).trim() }
                .firstOrNull { it.isNotBlank() && !it.startsWith("isbn_") }
                ?: iaArr.optString(0).trim().takeIf { it.isNotBlank() }
                ?: continue

            val title = doc.optString("title").trim()
            if (title.isBlank()) continue
            val authorArr = doc.optJSONArray("author_name")
            val author = if (authorArr != null && authorArr.length() > 0) {
                authorArr.optString(0).ifBlank { "Unknown Author" }
            } else {
                "Unknown Author"
            }
            val coverId = doc.optInt("cover_i", 0)
            val coverUrl = if (coverId > 0) {
                "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
            } else {
                "https://archive.org/services/img/$iaId"
            }
            val key = doc.optString("key").substringAfterLast("/").ifBlank { iaId }
            val estimate = GermanCefrEstimator.estimateFromMetadata(null, title, author, fallbackLevel = fallbackLevel)

            list.add(
                GermanBook(
                    id = "ol_${key.replace(Regex("[^a-zA-Z0-9._-]"), "_")}",
                    title = title,
                    author = author,
                    cefrLevel = estimate.level,
                    tierOrder = SeedGermanBooks.tierOrderOf(estimate.level),
                    summaryEn = "${estimate.note} · Open Library (Public Domain)",
                    summaryAz = "${estimate.note} · Open Library (Açıq mənbə)",
                    summaryTr = "${estimate.note} · Open Library (Kamu Malı)",
                    sourceLabel = "Open Library (Public Domain)",
                    downloadUrl = "ia_resolve://$iaId",
                    coverUrl = coverUrl,
                    wordCountHint = "Open Library",
                    isBundled = false,
                    levelSource = estimate.source,
                )
            )
        }
        return list
    }

    fun parseWikisourceSearchJson(rawJson: String, fallbackLevel: String = "B2"): List<GermanBook> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val hits = root.optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        val list = mutableListOf<GermanBook>()

        for (i in 0 until hits.length()) {
            val hit = hits.optJSONObject(i) ?: continue
            val title = hit.optString("title").trim()
            val pageId = hit.optInt("pageid", -1)
            if (title.isBlank() || pageId <= 0) continue

            val snippetPlain = LocalBookParser.stripHtmlToPlainText(hit.optString("snippet"))
            val wordCount = hit.optInt("wordcount", 0)
            val estimate = GermanCefrEstimator.estimateFromMetadata(
                gutenbergId = null,
                title = title,
                author = "",
                subjectsHint = snippetPlain,
                fallbackLevel = fallbackLevel,
            )
            val encodedTitle = URLEncoder.encode(title, "UTF-8")

            list.add(
                GermanBook(
                    id = "ws_$pageId",
                    title = title,
                    author = "Wikisource (DE)",
                    cefrLevel = estimate.level,
                    tierOrder = SeedGermanBooks.tierOrderOf(estimate.level),
                    summaryEn = snippetPlain.ifBlank { "${estimate.note} · de.wikisource.org" },
                    summaryAz = snippetPlain.ifBlank { "${estimate.note} · de.wikisource.org" },
                    summaryTr = snippetPlain.ifBlank { "${estimate.note} · de.wikisource.org" },
                    sourceLabel = "German Wikisource (Public Domain)",
                    downloadUrl = "wikisource_parse://$encodedTitle",
                    coverUrl = "",
                    wordCountHint = if (wordCount > 0) "~$wordCount words" else "Wikisource DE",
                    isBundled = false,
                    levelSource = estimate.source,
                )
            )
        }
        return list
    }
}
