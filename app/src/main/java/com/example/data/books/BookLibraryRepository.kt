package com.example.data.books

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DownloadedBookMeta(
    val id: String,
    val title: String,
    val author: String,
    val cefrLevel: String,
    val sourceLabel: String,
    val gutenbergId: Int?,
    val coverUrl: String = "",
    val levelSource: String = "curated",
    val sizeBytes: Long,
    val downloadedAtMs: Long,
)

class BookLibraryRepository(private val appContext: Context) {

    private val booksDir = File(appContext.filesDir, "german_books").apply { mkdirs() }
    private val metaFile = File(booksDir, "downloaded_meta.json")

    fun fileFor(bookId: String): File {
        val safe = bookId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(booksDir, "$safe.txt")
    }

    fun isDownloaded(bookId: String): Boolean {
        val f = fileFor(bookId)
        return f.exists() && f.length() > 32L
    }

    fun listDownloadedMetadata(): List<DownloadedBookMeta> {
        val raw = runCatching { if (metaFile.exists()) metaFile.readText(Charsets.UTF_8) else "" }.getOrDefault("")
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id")
                if (id.isBlank() || !isDownloaded(id)) return@mapNotNull null
                val gid = if (obj.has("gutenbergId") && !obj.isNull("gutenbergId")) obj.optInt("gutenbergId") else null
                val cover = obj.optString("coverUrl", "").ifBlank {
                    gid?.let { SeedGermanBooks.gutenbergCoverUrl(it) }.orEmpty()
                }
                DownloadedBookMeta(
                    id = id,
                    title = obj.optString("title", id),
                    author = obj.optString("author", "Unknown"),
                    cefrLevel = obj.optString("cefrLevel", "B1"),
                    sourceLabel = obj.optString("sourceLabel", "Project Gutenberg"),
                    gutenbergId = gid,
                    coverUrl = cover,
                    levelSource = obj.optString("levelSource", if (gid != null) "measured" else "measured"),
                    sizeBytes = fileFor(id).length(),
                    downloadedAtMs = obj.optLong("downloadedAtMs", 0L),
                )
            }.sortedByDescending { it.downloadedAtMs }
        }.getOrDefault(emptyList())
    }

    private fun saveDownloadedMetadata(list: List<DownloadedBookMeta>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("author", m.author)
                    put("cefrLevel", m.cefrLevel)
                    put("sourceLabel", m.sourceLabel)
                    if (m.gutenbergId != null) put("gutenbergId", m.gutenbergId)
                    put("coverUrl", m.coverUrl)
                    put("levelSource", m.levelSource)
                    put("sizeBytes", m.sizeBytes)
                    put("downloadedAtMs", m.downloadedAtMs)
                }
            )
        }
        metaFile.writeText(arr.toString(), Charsets.UTF_8)
    }

    suspend fun loadBookText(book: GermanBook): String = withContext(Dispatchers.IO) {
        val local = fileFor(book.id)
        if (local.exists() && local.length() > 32L) {
            return@withContext runCatching { local.readText(Charsets.UTF_8) }
                .getOrDefault(book.bundledChapters.joinToString("\n\n"))
        }
        book.bundledChapters.joinToString("\n\n")
    }

    suspend fun saveLocalImportedBook(
        title: String,
        rawText: String,
        cefrLevel: String = "B1",
    ): Result<GermanBook> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = stripGutenbergBoilerplate(rawText).trim()
            require(cleaned.isNotBlank()) { "Selected file is empty." }
            val id = "local_book_${System.currentTimeMillis()}"
            val target = fileFor(id)
            target.writeText(cleaned, Charsets.UTF_8)

            val measured = GermanCefrEstimator.estimateFromText(cleaned)
            val finalLevel = measured.level.ifBlank { cefrLevel }

            val meta = DownloadedBookMeta(
                id = id,
                title = title.ifBlank { "Imported Book" },
                author = "Local Import",
                cefrLevel = finalLevel,
                sourceLabel = "Local file (.txt/.md)",
                gutenbergId = null,
                coverUrl = "",
                levelSource = measured.source,
                sizeBytes = target.length(),
                downloadedAtMs = System.currentTimeMillis(),
            )
            val existing = listDownloadedMetadata().filterNot { it.id == id }
            saveDownloadedMetadata(listOf(meta) + existing)

            GermanBook(
                id = id,
                title = meta.title,
                author = meta.author,
                cefrLevel = finalLevel,
                tierOrder = SeedGermanBooks.tierOrderOf(finalLevel),
                summaryEn = measured.note,
                summaryAz = measured.note,
                summaryTr = measured.note,
                sourceLabel = meta.sourceLabel,
                levelSource = measured.source,
                wordCountHint = "~${cleaned.split(Regex("\\s+")).size} words",
                isBundled = false,
            )
        }
    }

    suspend fun importLocalBookUri(
        uri: Uri,
        displayName: String,
        fallbackLevel: String = "B1",
    ): Result<GermanBook> = withContext(Dispatchers.IO) {
        runCatching {
            val ext = displayName.substringAfterLast('.', "").lowercase()
            val cleanTitle = displayName.substringBeforeLast('.').ifBlank { "Imported Book" }
            val parsed: ParsedLocalBook = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                when (ext) {
                    "epub" -> LocalBookParser.parseEpub(stream, cleanTitle).getOrThrow()
                    "pdf" -> LocalBookParser.parsePdf(appContext, stream, cleanTitle).getOrThrow()
                    else -> {
                        val txt = stream.bufferedReader(Charsets.UTF_8).readText()
                        ParsedLocalBook(cleanTitle, "Local file (.$ext)", txt, "Local file (.${ext.ifBlank { "txt" }})")
                    }
                }
            } ?: error("Could not open selected file.")

            val cleaned = stripGutenbergBoilerplate(parsed.text).trim()
            require(cleaned.isNotBlank()) { "Selected file did not contain readable text." }
            val id = "local_book_${System.currentTimeMillis()}"
            val target = fileFor(id)
            target.writeText(cleaned, Charsets.UTF_8)

            val measured = GermanCefrEstimator.estimateFromText(cleaned)
            val finalLevel = measured.level.ifBlank { fallbackLevel }

            val meta = DownloadedBookMeta(
                id = id,
                title = parsed.title,
                author = parsed.author,
                cefrLevel = finalLevel,
                sourceLabel = "${parsed.formatLabel} · ${measured.note}",
                gutenbergId = null,
                coverUrl = "",
                levelSource = measured.source,
                sizeBytes = target.length(),
                downloadedAtMs = System.currentTimeMillis(),
            )
            val existing = listDownloadedMetadata().filterNot { it.id == id }
            saveDownloadedMetadata(listOf(meta) + existing)

            GermanBook(
                id = id,
                title = meta.title,
                author = meta.author,
                cefrLevel = finalLevel,
                tierOrder = SeedGermanBooks.tierOrderOf(finalLevel),
                summaryEn = "${parsed.formatLabel} · ${measured.note}",
                summaryAz = "${parsed.formatLabel} · ${measured.note}",
                summaryTr = "${parsed.formatLabel} · ${measured.note}",
                sourceLabel = meta.sourceLabel,
                wordCountHint = "~${cleaned.split(Regex("\\s+")).size} words",
                isBundled = false,
                levelSource = measured.source,
            )
        }
    }

    suspend fun downloadBook(book: GermanBook): Result<File> = withContext(Dispatchers.IO) {
        // Resolve special dynamic source schemes (Internet Archive / Open Library / Wikisource DE)
        if (book.downloadUrl.startsWith("ia_resolve://")) {
            return@withContext downloadFromInternetArchive(book, book.downloadUrl.removePrefix("ia_resolve://"))
        }
        if (book.downloadUrl.startsWith("sprachweg_text://")) {
            return@withContext runCatching {
                val url = book.downloadUrl.removePrefix("sprachweg_text://")
                saveDownloadedText(book, httpGetUtf8(url, timeoutMs = 20_000, maxBytes = 3 * 1024 * 1024))
            }
        }
        if (book.downloadUrl.startsWith("wiki_parse://")) {
            val (host, page) = book.downloadUrl.removePrefix("wiki_parse://").split('/', limit = 2)
            return@withContext downloadFromWiki(book, host, page)
        }
        if (book.downloadUrl.startsWith("wikisource_parse://")) {
            return@withContext downloadFromWikisource(book, book.downloadUrl.removePrefix("wikisource_parse://"))
        }

        val candidates = buildList {
            if (book.downloadUrl.isNotBlank()) add(book.downloadUrl)
            if (book.fallbackUrl.isNotBlank() && book.fallbackUrl != book.downloadUrl) add(book.fallbackUrl)
            if (book.gutenbergId != null) {
                add("https://www.gutenberg.org/cache/epub/${book.gutenbergId}/pg${book.gutenbergId}.txt")
                add("https://www.gutenberg.org/files/${book.gutenbergId}/${book.gutenbergId}-0.txt")
            }
        }.distinct()

        if (candidates.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No download URL available for this book."))
        }

        var lastError: Throwable? = null
        for (urlStr in candidates) {
            val attempt = runCatching {
                val raw = httpGetUtf8(urlStr, timeoutMs = 20_000, maxBytes = 6 * 1024 * 1024)
                val cleaned = stripGutenbergBoilerplate(raw).trim()
                check(cleaned.length >= 120) { "Downloaded file did not contain readable book text." }
                val target = fileFor(book.id)
                target.writeText(cleaned, Charsets.UTF_8)

                // Preserve curated level for well-known classics; measure unknown books directly from their German text
                val evaluated = if (book.levelSource == "curated" && book.gutenbergId != null) {
                    val curated = GermanCefrEstimator.estimateFromMetadata(book.gutenbergId, book.title, book.author)
                    if (curated.source == "curated") curated else GermanCefrEstimator.estimateFromText(cleaned)
                } else {
                    GermanCefrEstimator.estimateFromText(cleaned)
                }

                val meta = DownloadedBookMeta(
                    id = book.id,
                    title = book.title,
                    author = book.author,
                    cefrLevel = evaluated.level,
                    sourceLabel = "${book.sourceLabel} · ${evaluated.note}",
                    gutenbergId = book.gutenbergId,
                    coverUrl = book.coverUrl.ifBlank {
                        book.gutenbergId?.let { SeedGermanBooks.gutenbergCoverUrl(it) }.orEmpty()
                    },
                    levelSource = evaluated.source,
                    sizeBytes = target.length(),
                    downloadedAtMs = System.currentTimeMillis(),
                )
                val existing = listDownloadedMetadata().filterNot { it.id == book.id }
                saveDownloadedMetadata(listOf(meta) + existing)
                target
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("Download failed. Check your internet connection."))
    }

    suspend fun deleteDownloadedBook(bookId: String) = withContext(Dispatchers.IO) {
        runCatching { fileFor(bookId).delete() }
        val updated = listDownloadedMetadata().filterNot { it.id == bookId }
        saveDownloadedMetadata(updated)
    }

    private fun saveDownloadedText(book: GermanBook, rawText: String): File {
        val cleaned = stripGutenbergBoilerplate(rawText).trim()
        check(cleaned.length >= 80) { "Downloaded item did not contain readable German text." }
        val target = fileFor(book.id)
        target.writeText(cleaned, Charsets.UTF_8)

        val evaluated = GermanCefrEstimator.estimateFromText(cleaned)
        val meta = DownloadedBookMeta(
            id = book.id,
            title = book.title,
            author = book.author,
            cefrLevel = evaluated.level,
            sourceLabel = "${book.sourceLabel} · ${evaluated.note}",
            gutenbergId = book.gutenbergId,
            coverUrl = book.coverUrl,
            levelSource = evaluated.source,
            sizeBytes = target.length(),
            downloadedAtMs = System.currentTimeMillis(),
        )
        val existing = listDownloadedMetadata().filterNot { it.id == book.id }
        saveDownloadedMetadata(listOf(meta) + existing)
        return target
    }

    private fun downloadFromInternetArchive(book: GermanBook, identifier: String): Result<File> = runCatching {
        val metaJson = httpGetUtf8("https://archive.org/metadata/$identifier/files", timeoutMs = 15_000, maxBytes = 2 * 1024 * 1024)
        val txtUrl = ExternalBookSources.pickBestInternetArchiveTxtUrl(identifier, metaJson)
            ?: error("No plain-text edition found on Internet Archive for this item. Try another book or Gutenberg.")
        val raw = httpGetUtf8(txtUrl, timeoutMs = 25_000, maxBytes = 6 * 1024 * 1024)
        saveDownloadedText(book, raw)
    }

    // Wikimedia serves the API under /w/, some other wikis at the root.
    private fun wikiApi(host: String, query: String): String {
        fun call(path: String) = httpGetUtf8("https://$host$path?$query", timeoutMs = 12_000, maxBytes = 3 * 1024 * 1024)
            .also { check(it.trimStart().startsWith("{")) { "No API response from $host" } }
        return runCatching { call("/w/api.php") }.getOrElse { call("/api.php") }
    }

    private fun downloadFromWiki(book: GermanBook, host: String, page: String): Result<File> = runCatching {
        val json = wikiApi(host, "action=parse&page=$page&prop=text&format=json")
        val html = JSONObject(json).getJSONObject("parse").getJSONObject("text").getString("*")
        val plain = LocalBookParser.stripHtmlToPlainText(html)
        check(plain.length >= 60) { "This page is empty." }
        saveDownloadedText(book, "$plain\n\nQuelle: $host (CC BY-SA)")
    }

    private fun downloadFromWikisource(book: GermanBook, encodedTitle: String): Result<File> = runCatching {
        val endpoint = "https://de.wikisource.org/w/api.php?action=parse&page=$encodedTitle&prop=text&format=json"
        val json = httpGetUtf8(endpoint, timeoutMs = 15_000, maxBytes = 3 * 1024 * 1024)
        val html = JSONObject(json).optJSONObject("parse")?.optJSONObject("text")?.optString("*").orEmpty()
        val plain = LocalBookParser.stripHtmlToPlainText(html)
        check(plain.length >= 60) { "This Wikisource page is only an index or empty stub." }
        saveDownloadedText(book, plain)
    }

    /**
     * Searches selected legitimate public-domain German libraries:
     * Project Gutenberg OPDS, Internet Archive, Open Library, and German Wikisource.
     */
    suspend fun searchOnlineBooks(
        query: String,
        source: BookSearchSource = BookSearchSource.ALL,
        fallbackLevel: String = "B2",
    ): Result<List<GermanBook>> = withContext(Dispatchers.IO) {
        coroutineScope {
            val trimmed = query.trim()

            suspend fun fetchGutenberg(): Result<List<GermanBook>> = runCatching {
                val opdsQuery = if (trimmed.isBlank()) "l.de" else "$trimmed l.de"
                val encoded = URLEncoder.encode(opdsQuery, "UTF-8")
                val endpoint = "https://www.gutenberg.org/ebooks/search.opds/?query=$encoded&sort_order=downloads"
                val xml = httpGetUtf8(endpoint, timeoutMs = 12_000, maxBytes = 2 * 1024 * 1024)
                parseGutenbergOpdsXml(xml, fallbackLevel)
            }

            suspend fun fetchArchive(): Result<List<GermanBook>> = runCatching {
                val q = if (trimmed.isBlank()) {
                    "(language:ger OR language:German) AND mediatype:texts"
                } else {
                    "(language:ger OR language:German) AND mediatype:texts AND $trimmed"
                }
                val encoded = URLEncoder.encode(q, "UTF-8")
                val endpoint = "https://archive.org/advancedsearch.php?q=$encoded&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=downloads&rows=12&output=json&sort[]=downloads+desc"
                val json = httpGetUtf8(endpoint, timeoutMs = 12_000, maxBytes = 2 * 1024 * 1024)
                ExternalBookSources.parseInternetArchiveJson(json, fallbackLevel)
            }

            suspend fun fetchOpenLibrary(): Result<List<GermanBook>> = runCatching {
                val q = trimmed.ifBlank { "deutsch" }
                val encoded = URLEncoder.encode(q, "UTF-8")
                val endpoint = "https://openlibrary.org/search.json?q=$encoded&language=ger&fields=key,title,author_name,cover_i,ia,has_fulltext,ebook_access&limit=16"
                val json = httpGetUtf8(endpoint, timeoutMs = 12_000, maxBytes = 2 * 1024 * 1024)
                ExternalBookSources.parseOpenLibraryJson(json, fallbackLevel)
            }

            suspend fun fetchWikisource(): Result<List<GermanBook>> = runCatching {
                val q = trimmed.ifBlank { "Märchen" }
                val encoded = URLEncoder.encode(q, "UTF-8")
                val endpoint = "https://de.wikisource.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=12&format=json"
                val json = httpGetUtf8(endpoint, timeoutMs = 12_000, maxBytes = 2 * 1024 * 1024)
                ExternalBookSources.parseWikisourceSearchJson(json, fallbackLevel)
            }

            suspend fun fetchWiki(wiki: BookSearchSource): Result<List<GermanBook>> = runCatching {
                val q = URLEncoder.encode(trimmed.ifBlank { "Deutschland" }, "UTF-8")
                val json = wikiApi(wiki.wikiHost, "action=query&list=search&srsearch=$q&srlimit=8&format=json")
                val hits = JSONObject(json).getJSONObject("query").getJSONArray("search")
                (0 until hits.length()).map { i ->
                    val hit = hits.getJSONObject(i)
                    val title = hit.getString("title")
                    val summary = LocalBookParser.stripHtmlToPlainText(hit.optString("snippet"))
                    GermanBook(
                        id = "${wiki.id}_${hit.getInt("pageid")}",
                        title = title,
                        author = wiki.label,
                        cefrLevel = wiki.wikiLevel,
                        tierOrder = SeedGermanBooks.tierOrderOf(wiki.wikiLevel),
                        summaryEn = summary,
                        summaryAz = summary,
                        summaryTr = summary,
                        sourceLabel = "${wiki.label} (${wiki.wikiHost}, CC BY-SA)",
                        downloadUrl = "wiki_parse://${wiki.wikiHost}/${URLEncoder.encode(title, "UTF-8")}",
                        coverUrl = "",
                        wordCountHint = wiki.label,
                        isBundled = false,
                    )
                }
            }
            val wikis = BookSearchSource.entries.filter { it.wikiHost.isNotEmpty() }

            // Text files in the app's own repository, downloadables/books.
            suspend fun fetchSprachWeg(): Result<List<GermanBook>> = runCatching {
                val base = "https://raw.githubusercontent.com/Agayev033/SprachWeg/main/"
                val tree = JSONObject(httpGetUtf8(base + "downloadables/index.json", timeoutMs = 12_000, maxBytes = 1024 * 1024))
                    .getJSONArray("tree")
                (0 until tree.length()).map { tree.getJSONObject(it) }
                    .filter {
                        val path = it.getString("path")
                        path.startsWith("downloadables/books/") &&
                            (path.endsWith(".txt") || path.endsWith(".md")) &&
                            path.substringAfterLast('/').contains(trimmed, ignoreCase = true)
                    }
                    .map { entry ->
                        val path = entry.getString("path")
                        // Optional level prefix in the file name, such as "A2 - Title.txt".
                        val name = path.substringAfterLast('/').substringBeforeLast('.')
                        val level = Regex("^(A1|A2|B1|B2|C1|C2) - ").find(name)?.groupValues?.get(1) ?: "A1"
                        val title = name.removePrefix("$level - ")
                        val url = base + path.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                        GermanBook(
                            id = "sprachweg_${entry.getString("sha").take(12)}",
                            title = title,
                            author = "SprachWeg",
                            cefrLevel = level,
                            tierOrder = SeedGermanBooks.tierOrderOf(level),
                            summaryEn = "From the SprachWeg repository",
                            summaryAz = "SprachWeg repozitoriyasından",
                            summaryTr = "SprachWeg deposundan",
                            sourceLabel = "SprachWeg GitHub",
                            downloadUrl = "sprachweg_text://$url",
                            coverUrl = "",
                            wordCountHint = "SprachWeg",
                            isBundled = false,
                        )
                    }
            }

            when (source) {
                BookSearchSource.SPRACHWEG -> fetchSprachWeg()
                BookSearchSource.KLEXIKON, BookSearchSource.MINIKLEXIKON,
                BookSearchSource.WIKIVOYAGE, BookSearchSource.WIKIBOOKS -> fetchWiki(source)
                BookSearchSource.GUTENBERG -> fetchGutenberg()
                BookSearchSource.ARCHIVE -> fetchArchive()
                BookSearchSource.OPEN_LIBRARY -> fetchOpenLibrary()
                BookSearchSource.WIKISOURCE -> fetchWikisource()
                BookSearchSource.ALL -> {
                    val gJob = async { fetchGutenberg() }
                    val aJob = async { fetchArchive() }
                    val oJob = async { fetchOpenLibrary() }
                    val wJob = async { fetchWikisource() }
                    val wikiJobs = wikis.map { async { fetchWiki(it) } }
                    val results = listOf(gJob.await(), aJob.await(), oJob.await(), wJob.await()) +
                        wikiJobs.map { it.await() } + async { fetchSprachWeg() }.await()
                    val merged = results.flatMap { it.getOrNull().orEmpty() }
                    if (merged.isNotEmpty() || results.any { it.isSuccess }) {
                        Result.success(merged)
                    } else {
                        val firstErr = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                            ?: IllegalStateException("Could not reach book sources.")
                        Result.failure(firstErr)
                    }
                }
            }
        }
    }

    private fun httpGetUtf8(urlStr: String, timeoutMs: Int, maxBytes: Int): String {
        var currentUrl = urlStr
        var redirects = 0
        while (redirects < 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SprachWeg-Android/1.0 (German Learning Reader)")
                setRequestProperty("Accept", "application/atom+xml, application/xml, text/plain, application/json, */*")
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location").orEmpty()
                    if (loc.isBlank()) error("HTTP redirect without Location header")
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    error("Server returned HTTP $code")
                }
                val bytes = conn.inputStream.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) break
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
                return String(bytes, Charsets.UTF_8)
            } finally {
                conn.disconnect()
            }
        }
        error("Too many redirects while loading $urlStr")
    }

    companion object {
        private val entryRegex = Regex("<entry>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val idRegex = Regex("""<id>.*?/ebooks/(\d+)\.opds</id>""", RegexOption.IGNORE_CASE)
        private val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val contentRegex = Regex("""<content[^>]*>(.*?)</content>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        fun parseGutenbergOpdsXml(rawXml: String, fallbackLevel: String = "B2"): List<GermanBook> {
            if (rawXml.isBlank()) return emptyList()
            val list = mutableListOf<GermanBook>()
            val seenIds = mutableSetOf<Int>()

            for (match in entryRegex.findAll(rawXml)) {
                val block = match.groupValues[1]
                val gid = idRegex.find(block)?.groupValues?.get(1)?.toIntOrNull() ?: continue
                if (!seenIds.add(gid)) continue

                val rawTitle = decodeXmlEntities(titleRegex.find(block)?.groupValues?.get(1).orEmpty())
                    .replace(Regex("""[\r\n\t]+"""), " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                val cleanTitle = rawTitle.replace(Regex("""\s*\(German\)\s*$""", RegexOption.IGNORE_CASE), "").trim()
                if (cleanTitle.isBlank()) continue

                val author = decodeXmlEntities(contentRegex.find(block)?.groupValues?.get(1).orEmpty())
                    .replace(Regex("""[\r\n\t]+"""), " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .ifBlank { "Unknown Author" }

                val estimate = GermanCefrEstimator.estimateFromMetadata(
                    gutenbergId = gid,
                    title = cleanTitle,
                    author = author,
                    fallbackLevel = fallbackLevel,
                )

                list.add(
                    GermanBook(
                        id = "gutenberg_$gid",
                        title = cleanTitle,
                        author = author,
                        cefrLevel = estimate.level,
                        tierOrder = SeedGermanBooks.tierOrderOf(estimate.level),
                        summaryEn = "${estimate.note} · Project Gutenberg #$gid",
                        summaryAz = "${estimate.note} · Project Gutenberg #$gid",
                        summaryTr = "${estimate.note} · Project Gutenberg #$gid",
                        sourceLabel = "Project Gutenberg (Public Domain #$gid)",
                        downloadUrl = "https://www.gutenberg.org/cache/epub/$gid/pg$gid.txt",
                        fallbackUrl = "https://www.gutenberg.org/files/$gid/$gid-0.txt",
                        gutenbergId = gid,
                        coverUrl = SeedGermanBooks.gutenbergCoverUrl(gid),
                        levelSource = estimate.source,
                        wordCountHint = "Public Domain • #${gid}",
                        isBundled = false,
                    )
                )
            }
            return list
        }

        private fun decodeXmlEntities(text: String): String {
            return text
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace(Regex("""&#(\d+);""")) { m ->
                    m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
                }
        }

        fun stripGutenbergBoilerplate(raw: String): String {
            var text = raw.replace("\r\n", "\n").replace("\r", "\n").trimStart('\uFEFF')
            val startRegex = Regex("""\*\*\*\s*START OF (?:THE|THIS) PROJECT GUTENBERG EBOOK[^\n]*\*\*\*""", RegexOption.IGNORE_CASE)
            val endRegex = Regex("""\*\*\*\s*END OF (?:THE|THIS) PROJECT GUTENBERG EBOOK[^\n]*\*\*\*""", RegexOption.IGNORE_CASE)
            val startMatch = startRegex.find(text)
            if (startMatch != null) {
                text = text.substring(startMatch.range.last + 1)
            }
            val endMatch = endRegex.find(text)
            if (endMatch != null) {
                text = text.substring(0, endMatch.range.first)
            }
            return text.trim()
        }

        fun paginateParagraphs(raw: String, maxWordsPerPage: Int = 240): List<List<String>> {
            val normalized = raw.replace("\r\n", "\n").replace("\r", "\n").trim()
            if (normalized.isBlank()) return emptyList()

            val paragraphs = normalized
                .split(Regex("""\n{2,}"""))
                .map { block -> block.replace("\n", " ").replace(Regex("""[ \t]+"""), " ").trim() }
                .filter { it.isNotEmpty() }

            if (paragraphs.isEmpty()) return emptyList()

            val pages = mutableListOf<List<String>>()
            var currentPage = mutableListOf<String>()
            var currentWords = 0

            for (para in paragraphs) {
                val wordCount = para.split(Regex("""\s+""")).size
                if (currentPage.isNotEmpty() && currentWords + wordCount > maxWordsPerPage) {
                    pages.add(currentPage)
                    currentPage = mutableListOf()
                    currentWords = 0
                }
                if (wordCount > maxWordsPerPage * 2) {
                    val chunks = para.split(Regex("""(?<=[.!?])\s+"""))
                    var acc = StringBuilder()
                    var accWords = 0
                    for (sent in chunks) {
                        val sw = sent.split(Regex("""\s+""")).size
                        if (acc.isNotEmpty() && accWords + sw > maxWordsPerPage) {
                            currentPage.add(acc.toString().trim())
                            pages.add(currentPage)
                            currentPage = mutableListOf()
                            currentWords = 0
                            acc = StringBuilder()
                            accWords = 0
                        }
                        if (acc.isNotEmpty()) acc.append(' ')
                        acc.append(sent)
                        accWords += sw
                    }
                    if (acc.isNotEmpty()) {
                        currentPage.add(acc.toString().trim())
                        currentWords += accWords
                    }
                } else {
                    currentPage.add(para)
                    currentWords += wordCount
                }
            }
            if (currentPage.isNotEmpty()) pages.add(currentPage)
            return pages
        }

        fun parseGutendexJson(rawJson: String, fallbackLevel: String = "B2"): List<GermanBook> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val results = root.optJSONArray("results") ?: return emptyList()
            val list = mutableListOf<GermanBook>()

            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val id = item.optInt("id", -1)
                if (id <= 0) continue
                val title = item.optString("title").trim()
                if (title.isBlank()) continue

                val formats = item.optJSONObject("formats") ?: continue
                val plainUtf8 = formats.optString("text/plain; charset=utf-8")
                    .ifBlank { formats.optString("text/plain; charset=us-ascii") }
                    .ifBlank { formats.optString("text/plain") }
                if (plainUtf8.isBlank() || plainUtf8.endsWith(".zip", ignoreCase = true)) continue

                val authorsArr = item.optJSONArray("authors")
                val author = if (authorsArr != null && authorsArr.length() > 0) {
                    authorsArr.optJSONObject(0)?.optString("name").orEmpty().ifBlank { "Unknown Author" }
                } else {
                    "Unknown Author"
                }

                val dlCount = item.optInt("download_count", 0)
                val subjectsHint = buildSubjectsHint(item.optJSONArray("subjects"), dlCount)
                val estimate = GermanCefrEstimator.estimateFromMetadata(id, title, author, subjectsHint, fallbackLevel)

                list.add(
                    GermanBook(
                        id = "gutenberg_$id",
                        title = title,
                        author = author,
                        cefrLevel = estimate.level,
                        tierOrder = SeedGermanBooks.tierOrderOf(estimate.level),
                        summaryEn = "${estimate.note} · $subjectsHint",
                        summaryAz = "${estimate.note} · $subjectsHint",
                        summaryTr = "${estimate.note} · $subjectsHint",
                        sourceLabel = "Project Gutenberg (Public Domain #$id)",
                        downloadUrl = plainUtf8.replace("http://", "https://"),
                        fallbackUrl = "https://www.gutenberg.org/cache/epub/$id/pg$id.txt",
                        gutenbergId = id,
                        coverUrl = SeedGermanBooks.gutenbergCoverUrl(id),
                        levelSource = estimate.source,
                        wordCountHint = if (dlCount > 0) "$dlCount downloads" else "Public Domain",
                        isBundled = false,
                    )
                )
            }
            return list
        }

        private fun buildSubjectsHint(subjects: JSONArray?, downloads: Int): String {
            val tags = mutableListOf<String>()
            if (subjects != null) {
                for (i in 0 until minOf(2, subjects.length())) {
                    val s = subjects.optString(i).trim()
                    if (s.isNotBlank()) tags.add(s)
                }
            }
            val base = if (tags.isNotEmpty()) tags.joinToString(" • ") else "German public-domain eBook"
            return if (downloads > 0) "$base · $downloads downloads" else base
        }

        fun formatFileSize(bytes: Long): String = when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
