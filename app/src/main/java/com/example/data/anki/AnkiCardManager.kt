package com.example.data.anki

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.data.database.FlashcardEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.zip.ZipInputStream

data class AnkiImportResult(
    val cards: List<FlashcardEntity>,
    val skippedCount: Int = 0,
    val formatLabel: String = "Anki Deck",
    val warning: String? = null,
)

/**
 * Pure-Kotlin helpers for parsing Anki plain-text (.txt/.tsv/.csv) decks,
 * exporting SprachWeg flashcards as Anki-ready TSV, and cleaning HTML/cloze markup.
 */
object AnkiTextCodec {
    private val htmlTagRegex = Regex("<[^>]+>")
    private val clozeRegex = Regex("\\{\\{c\\d+::([^:}]+)(?:::[^}]+)?\\}\\}")
    private val soundTagRegex = Regex("\\[sound:[^]]+]")
    private val articleRegex = Regex("^(der|die|das)\\s+(.+)$", RegexOption.IGNORE_CASE)

    fun cleanField(raw: String): String = raw
        .replace(soundTagRegex, "")
        .replace(clozeRegex, "$1")
        .replace("<br>", "\n", ignoreCase = true)
        .replace("<br/>", "\n", ignoreCase = true)
        .replace("<br />", "\n", ignoreCase = true)
        .replace(htmlTagRegex, "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace(Regex("[ \\t]{2,}"), " ")
        .trim()

    fun detectArticle(germanText: String): String =
        articleRegex.find(germanText.trim())?.groupValues?.get(1)?.lowercase().orEmpty()

    fun stableCardId(front: String, back: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("$front||$back".lowercase().toByteArray(Charsets.UTF_8))
        val hex = digest.take(8).joinToString("") { "%02x".format(it) }
        return "anki_$hex"
    }

    fun inferCefrFromTags(tagsRaw: String): String {
        val upper = tagsRaw.uppercase()
        return listOf("A0", "A1", "A2", "B1", "B2", "C1", "C2")
            .firstOrNull { Regex("\\b$it\\b|::$it\\b|_$it\\b").containsMatchIn(upper) }
            ?: "A1"
    }

    fun parseTextDeck(rawText: String, defaultLevel: String = "A1"): AnkiImportResult {
        val lines = rawText.replace("\r\n", "\n").replace("\r", "\n").split('\n')
        var delimiter = '\t'
        var explicitDelimiter = false
        val cards = mutableListOf<FlashcardEntity>()
        val seenIds = mutableSetOf<String>()
        var skipped = 0

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("#")) {
                val lower = trimmed.lowercase()
                if (lower.startsWith("#separator:")) {
                    explicitDelimiter = true
                    val sep = trimmed.substringAfter(":").trim().lowercase()
                    delimiter = when (sep) {
                        "tab", "\\t" -> '\t'
                        "comma", "," -> ','
                        "semicolon", ";" -> ';'
                        "pipe", "|" -> '|'
                        "space" -> ' '
                        else -> if (sep.length == 1) sep.first() else '\t'
                    }
                }
                continue
            }

            if (!explicitDelimiter) {
                delimiter = when {
                    '\t' in line -> '\t'
                    ';' in line && line.count { it == ';' } >= 1 -> ';'
                    '|' in line -> '|'
                    else -> ','
                }
                explicitDelimiter = true
            }

            val cols = splitDelimitedLine(line, delimiter)
            if (cols.size < 2) {
                skipped++
                continue
            }
            val front = cleanField(cols[0])
            val back = cleanField(cols[1])
            if (front.isBlank() || back.isBlank()) {
                skipped++
                continue
            }
            val example = cols.getOrNull(2)?.let(::cleanField).orEmpty()
            val tags = cols.getOrNull(3)?.let(::cleanField).orEmpty()
            val id = stableCardId(front, back)
            if (!seenIds.add(id)) {
                skipped++
                continue
            }
            val cefr = if (tags.isNotBlank()) inferCefrFromTags(tags) else defaultLevel
            cards += FlashcardEntity(
                id = id,
                vocabId = "",
                cefrLevel = cefr,
                cardType = "de_to_support",
                frontText = front,
                promptHint = if (tags.isNotBlank()) "Anki · ${tags.take(36)}" else "Anki Import",
                backEn = back,
                backAz = back,
                backTr = back,
                article = detectArticle(front),
                ipa = "",
                exampleDe = example,
                exampleEn = "",
                exampleAz = "",
                exampleTr = "",
                nextReviewAt = System.currentTimeMillis(),
            )
        }
        return AnkiImportResult(
            cards = cards,
            skippedCount = skipped,
            formatLabel = "Anki Text/TSV",
        )
    }

    private fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result += cur.toString()
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        result += cur.toString()
        return result
    }

    fun exportToAnkiTsv(cards: List<FlashcardEntity>): String = buildString {
        appendLine("#separator:tab")
        appendLine("#html:false")
        appendLine("#deck:SprachWeg German")
        appendLine("#tags column:4")
        cards.forEach { card ->
            val front = sanitizeTsv(card.frontText)
            val back = sanitizeTsv(
                buildString {
                    append(card.backEn)
                    if (card.backAz.isNotBlank() && card.backAz != card.backEn) append(" | AZ: ").append(card.backAz)
                    if (card.backTr.isNotBlank() && card.backTr != card.backEn) append(" | TR: ").append(card.backTr)
                    if (card.ipa.isNotBlank()) append(" [").append(card.ipa).append("]")
                }
            )
            val example = sanitizeTsv(card.exampleDe)
            val tag = "SprachWeg::${card.cefrLevel}::${card.cardType}"
            append(front).append('\t')
                .append(back).append('\t')
                .append(example).append('\t')
                .append(tag).append('\n')
        }
    }

    private fun sanitizeTsv(value: String): String =
        value.replace('\t', ' ').replace("\r\n", " / ").replace('\n', ' ').trim()
}

class AnkiCardManager(private val context: Context) {

    suspend fun importFromUri(uri: Uri, displayName: String, defaultLevel: String = "A1"): Result<AnkiImportResult> =
        withContext(Dispatchers.IO) {
            try {
                val lowerName = displayName.lowercase()
                if (lowerName.endsWith(".apkg") || lowerName.endsWith(".zip")) {
                    importApkg(uri, defaultLevel)
                } else {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                    } ?: return@withContext Result.failure(IllegalStateException("Could not open selected Anki file."))
                    val parsed = AnkiTextCodec.parseTextDeck(text, defaultLevel)
                    if (parsed.cards.isEmpty()) {
                        Result.failure(IllegalStateException("No flashcards found. Expected 2+ columns separated by tab, semicolon, or comma."))
                    } else {
                        Result.success(parsed)
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun importApkg(uri: Uri, defaultLevel: String): Result<AnkiImportResult> {
        val tempDb = File(context.cacheDir, "anki_import_${System.currentTimeMillis()}.sqlite")
        var foundZstdOnly = false
        var extracted = false
        try {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(raw).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        val name = entry.name.lowercase()
                        if (name == "collection.anki21b") {
                            foundZstdOnly = true
                        }
                        if (name == "collection.anki21" || name == "collection.anki2") {
                            // Prefer anki21 if encountered after anki2, or extract first match
                            if (!extracted || name == "collection.anki21") {
                                FileOutputStream(tempDb).use { out -> zis.copyTo(out) }
                                extracted = true
                            }
                        }
                        zis.closeEntry()
                    }
                }
            } ?: return Result.failure(IllegalStateException("Could not read selected .apkg archive."))

            if (!extracted) {
                return if (foundZstdOnly) {
                    Result.failure(
                        IllegalStateException(
                            "This .apkg uses Anki's newer compressed collection.anki21b (zstd) format. In Anki Desktop, re-export with 'Support older Anki versions' enabled or export as 'Notes in Plain Text (.txt)'."
                        )
                    )
                } else {
                    Result.failure(IllegalStateException("No collection.anki2 or collection.anki21 database found inside this .apkg archive."))
                }
            }

            val cards = mutableListOf<FlashcardEntity>()
            val seenIds = mutableSetOf<String>()
            var skipped = 0
            SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { sqlDb ->
                sqlDb.rawQuery("SELECT flds, tags FROM notes", null).use { cursor ->
                    val fldsIdx = cursor.getColumnIndex("flds")
                    val tagsIdx = cursor.getColumnIndex("tags")
                    while (cursor.moveToNext()) {
                        val rawFlds = if (fldsIdx >= 0) cursor.getString(fldsIdx).orEmpty() else ""
                        val rawTags = if (tagsIdx >= 0) cursor.getString(tagsIdx).orEmpty() else ""
                        val parts = rawFlds.split('\u001F')
                        val front = parts.getOrNull(0)?.let(AnkiTextCodec::cleanField).orEmpty()
                        val back = parts.getOrNull(1)?.let(AnkiTextCodec::cleanField).orEmpty()
                        if (front.isBlank() || back.isBlank()) {
                            skipped++
                            continue
                        }
                        val example = parts.getOrNull(2)?.let(AnkiTextCodec::cleanField).orEmpty()
                        val id = AnkiTextCodec.stableCardId(front, back)
                        if (!seenIds.add(id)) {
                            skipped++
                            continue
                        }
                        val cefr = if (rawTags.isNotBlank()) AnkiTextCodec.inferCefrFromTags(rawTags) else defaultLevel
                        cards += FlashcardEntity(
                            id = id,
                            vocabId = "",
                            cefrLevel = cefr,
                            cardType = "de_to_support",
                            frontText = front,
                            promptHint = if (rawTags.isNotBlank()) "APKG · ${rawTags.trim().take(36)}" else "Anki .apkg",
                            backEn = back,
                            backAz = back,
                            backTr = back,
                            article = AnkiTextCodec.detectArticle(front),
                            ipa = "",
                            exampleDe = example,
                            exampleEn = "",
                            exampleAz = "",
                            exampleTr = "",
                            nextReviewAt = System.currentTimeMillis(),
                        )
                    }
                }
            }

            if (cards.isEmpty()) {
                return Result.failure(IllegalStateException("No readable notes found inside the .apkg archive."))
            }
            return Result.success(
                AnkiImportResult(
                    cards = cards,
                    skippedCount = skipped,
                    formatLabel = "Anki .apkg",
                )
            )
        } finally {
            if (tempDb.exists()) tempDb.delete()
        }
    }
}
