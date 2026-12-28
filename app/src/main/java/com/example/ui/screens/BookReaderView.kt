package com.example.ui.screens

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.books.BookHighlight
import com.example.data.books.BookLibraryRepository
import com.example.data.books.BookReadingStats
import com.example.data.books.GermanBook
import com.example.data.books.ReaderStateStore
import com.example.data.books.ReaderThemePreset
import com.example.data.books.ReadingListStatus
import com.example.data.database.VocabEntry
import com.example.data.dictionary.GermanDictionaryClient
import com.example.data.dictionary.WiktionaryEntry
import com.example.data.downloads.SubtitleParser
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookReaderView(
    book: GermanBook,
    rawText: String,
    isDownloadedFull: Boolean,
    prefs: SharedPreferences,
    vocabIndex: Map<String, VocabEntry>,
    supportLanguage: SupportLanguage,
    onSpeak: (String, Float?) -> Unit,
    onAddFlashcard: (VocabEntry) -> Unit,
    onAddCustomWordCard: (String) -> Unit,
    onDownloadFullBook: (() -> Unit)? = null,
    isDownloading: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val pages = remember(book.id, rawText) {
        BookLibraryRepository.paginateParagraphs(rawText, maxWordsPerPage = 230)
            .ifEmpty { listOf(listOf(book.summaryEn)) }
    }
    val tocEntries = remember(pages) { ReaderStateStore.extractTableOfContents(pages) }

    var pageIndex by remember(book.id, pages.size) {
        mutableIntStateOf(prefs.getInt("page_${book.id}", 0).coerceIn(0, pages.lastIndex))
    }
    var bookmarkedPage by remember(book.id) { mutableIntStateOf(prefs.getInt("bm_${book.id}", -1)) }
    var readingStats by remember(book.id) { mutableStateOf(ReaderStateStore.loadStats(prefs, book.id)) }
    var highlights by remember(book.id) { mutableStateOf(ReaderStateStore.loadHighlights(prefs, book.id)) }

    // Appearance preferences
    var themePreset by remember { mutableStateOf(ReaderThemePreset.fromKey(prefs.getString("reader_theme", "system").orEmpty())) }
    var useSerif by remember { mutableStateOf(prefs.getBoolean("reader_serif", false)) }
    var lineSpacing by remember { mutableFloatStateOf(prefs.getFloat("reader_line_spacing", 1.5f)) }
    var fontSizeSp by remember { mutableFloatStateOf(prefs.getFloat("reader_font_sp", 18f)) }
    var readSpeed by remember { mutableFloatStateOf(prefs.getFloat("reader_speed", 0.9f)) }
    var sleepMinutes by remember { mutableIntStateOf(0) }

    // Follow-along TTS state
    val currentPageParagraphs = pages[pageIndex]
    val sentences = remember(pageIndex, rawText) {
        currentPageParagraphs.flatMap { p ->
            p.split(Regex("""(?<=[.!?])\s+""")).map { it.trim() }.filter { it.isNotEmpty() }
        }
    }
    var isFollowingAlong by remember { mutableStateOf(false) }
    var activeSentenceIdx by remember { mutableIntStateOf(-1) }

    // Bilingual gloss & dictionary lookup
    val translatedParagraphs = remember(book.id, pageIndex) { mutableStateMapOf<Int, String>() }
    var selectedWord by remember { mutableStateOf<String?>(null) }
    var wikiLoading by remember { mutableStateOf(false) }
    var wikiEntry by remember { mutableStateOf<WiktionaryEntry?>(null) }
    var wikiError by remember { mutableStateOf<String?>(null) }

    // Modals
    var showAppearance by remember { mutableStateOf(false) }
    var showToc by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showHighlights by remember { mutableStateOf(false) }
    var showChapterQuiz by remember { mutableStateOf(false) }
    var pendingHighlightQuote by remember { mutableStateOf<String?>(null) }
    var highlightNoteInput by remember { mutableStateOf("") }

    val matchedVocab = remember(selectedWord, vocabIndex) {
        selectedWord?.let { vocabIndex[SubtitleParser.normalizeWord(it)] }
    }

    // Save appearance & track pages read + reading list auto-update
    LaunchedEffect(themePreset, useSerif, lineSpacing, fontSizeSp, readSpeed) {
        prefs.edit()
            .putString("reader_theme", themePreset.key)
            .putBoolean("reader_serif", useSerif)
            .putFloat("reader_line_spacing", lineSpacing)
            .putFloat("reader_font_sp", fontSizeSp)
            .putFloat("reader_speed", readSpeed)
            .apply()
    }

    LaunchedEffect(book.id, pageIndex) {
        prefs.edit().putInt("page_${book.id}", pageIndex).apply()
        val pageWords = currentPageParagraphs.sumOf { it.split(Regex("\\s+")).size }
        val updated = readingStats.copy(
            status = if (readingStats.status == ReadingListStatus.NONE) ReadingListStatus.READING
            else if (pageIndex >= pages.lastIndex && pages.size > 1) ReadingListStatus.FINISHED
            else readingStats.status,
            pagesRead = maxOf(readingStats.pagesRead, pageIndex + 1),
            totalPages = pages.size,
            wordsReadEstimate = readingStats.wordsReadEstimate + pageWords,
        )
        readingStats = updated
        ReaderStateStore.saveStats(prefs, book.id, updated)
    }

    // Measure reading seconds gently for WPM estimate
    LaunchedEffect(book.id) {
        while (true) {
            delay(10_000L)
            val updated = readingStats.copy(readingSeconds = readingStats.readingSeconds + 10)
            readingStats = updated
            ReaderStateStore.saveStats(prefs, book.id, updated)
        }
    }

    // Read-aloud follow-along loop + sleep timer
    LaunchedEffect(isFollowingAlong, pageIndex, readSpeed, sleepMinutes) {
        if (!isFollowingAlong || sentences.isEmpty()) return@LaunchedEffect
        val deadlineMs = if (sleepMinutes > 0) System.currentTimeMillis() + sleepMinutes * 60_000L else Long.MAX_VALUE
        val start = if (activeSentenceIdx in sentences.indices) activeSentenceIdx else 0
        for (i in start until sentences.size) {
            if (!isFollowingAlong || System.currentTimeMillis() >= deadlineMs) {
                isFollowingAlong = false
                activeSentenceIdx = -1
                return@LaunchedEffect
            }
            activeSentenceIdx = i
            val sent = sentences[i]
            onSpeak(sent, readSpeed)
            val wordCnt = sent.split(Regex("\\s+")).size
            val waitMs = ((wordCnt * 420L) / readSpeed).toLong().coerceIn(2200L, 14_000L)
            delay(waitMs)
        }
        isFollowingAlong = false
        activeSentenceIdx = -1
    }

    val (readerBg, readerCardBg, readerTextColor) = when (themePreset) {
        ReaderThemePreset.SEPIA -> Triple(Color(0xFFF5ECD7), Color(0xFFFDF8EC), Color(0xFF2F261A))
        ReaderThemePreset.NIGHT -> Triple(Color(0xFF141820), Color(0xFF1D2330), Color(0xFFE2E6F0))
        ReaderThemePreset.BLACK -> Triple(Color(0xFF000000), Color(0xFF0B0B0D), Color(0xFFF1F1F3))
        ReaderThemePreset.SYSTEM -> Triple(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
    }
    val chosenFamily = if (useSerif) FontFamily.Serif else FontFamily.SansSerif

    if (showAppearance) {
        ReaderAppearanceDialog(
            themePreset = themePreset,
            useSerif = useSerif,
            lineSpacing = lineSpacing,
            fontSizeSp = fontSizeSp,
            sleepMinutes = sleepMinutes,
            readSpeed = readSpeed,
            onThemeChange = { themePreset = it },
            onSerifChange = { useSerif = it },
            onLineSpacingChange = { lineSpacing = it },
            onFontSizeChange = { fontSizeSp = it },
            onSleepMinutesChange = { sleepMinutes = it },
            onReadSpeedChange = { readSpeed = it },
            onDismiss = { showAppearance = false },
        )
    }
    if (showToc) {
        ReaderTocDialog(
            entries = tocEntries,
            currentPage = pageIndex,
            totalPages = pages.size,
            onJumpToPage = { pageIndex = it.coerceIn(0, pages.lastIndex); activeSentenceIdx = -1; isFollowingAlong = false },
            onDismiss = { showToc = false },
        )
    }
    if (showSearch) {
        ReaderInBookSearchDialog(
            pages = pages,
            onJumpToPage = { pageIndex = it.coerceIn(0, pages.lastIndex); activeSentenceIdx = -1; isFollowingAlong = false },
            onDismiss = { showSearch = false },
        )
    }
    if (showHighlights) {
        ReaderHighlightsDialog(
            highlights = highlights,
            onJumpToPage = { pageIndex = it.coerceIn(0, pages.lastIndex) },
            onDelete = { id ->
                highlights = highlights.filterNot { it.id == id }
                ReaderStateStore.saveHighlights(prefs, book.id, highlights)
            },
            onDismiss = { showHighlights = false },
        )
    }
    if (showChapterQuiz) {
        ReaderChapterQuizDialog(
            paragraphs = currentPageParagraphs,
            vocabIndex = vocabIndex,
            supportLanguage = supportLanguage,
            onDismiss = { showChapterQuiz = false },
        )
    }
    if (pendingHighlightQuote != null) {
        AlertDialog(
            onDismissRequest = { pendingHighlightQuote = null },
            title = { Text(com.example.core.tr("Save Highlight & Note")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("“${pendingHighlightQuote!!.take(120)}”", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = highlightNoteInput,
                        onValueChange = { highlightNoteInput = it },
                        label = { Text(com.example.core.tr("Personal note (optional)")) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = BookHighlight(
                        id = "hl_${System.currentTimeMillis()}",
                        bookId = book.id,
                        pageIndex = pageIndex,
                        quote = pendingHighlightQuote!!,
                        note = highlightNoteInput.trim(),
                        createdAtMs = System.currentTimeMillis(),
                    )
                    highlights = listOf(h) + highlights
                    ReaderStateStore.saveHighlights(prefs, book.id, highlights)
                    highlightNoteInput = ""
                    pendingHighlightQuote = null
                }) { Text(com.example.core.tr("Save")) }
            },
            dismissButton = { TextButton(onClick = { pendingHighlightQuote = null }) { Text(com.example.core.tr("Cancel")) } },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Power toolbar: TOC, Search, Follow-along, Appearance, Highlights, Bookmark
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CefrBadge(book.cefrLevel)
                OutlinedButton(
                    onClick = { isFollowingAlong = !isFollowingAlong },
                    modifier = Modifier.height(48.dp).testTag("reader_follow_along_btn"),
                ) {
                    Icon(if (isFollowingAlong) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(com.example.core.tr(if (isFollowingAlong) "Stop" else "Follow"))
                }
                IconButton(onClick = { showToc = true }, modifier = Modifier.testTag("reader_toc_btn")) {
                    Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "Table of contents", tint = readerTextColor)
                }
                IconButton(onClick = { showSearch = true }, modifier = Modifier.testTag("reader_inbook_search_btn")) {
                    Icon(Icons.Filled.Search, contentDescription = "Search inside book", tint = readerTextColor)
                }
                IconButton(onClick = { showHighlights = true }, modifier = Modifier.testTag("reader_highlights_btn")) {
                    Icon(Icons.Filled.BorderColor, contentDescription = "Highlights and notes", tint = readerTextColor)
                }
                IconButton(onClick = { showAppearance = true }, modifier = Modifier.testTag("reader_appearance_btn")) {
                    Icon(Icons.Filled.FormatSize, contentDescription = "Appearance and audio", tint = readerTextColor)
                }
                IconButton(onClick = { showChapterQuiz = true }, modifier = Modifier.testTag("reader_chapter_quiz_btn")) {
                    Icon(Icons.Filled.Quiz, contentDescription = "Chapter check quiz", tint = readerTextColor)
                }
                IconButton(
                    onClick = {
                        val nextBm = if (bookmarkedPage == pageIndex) -1 else pageIndex
                        bookmarkedPage = nextBm
                        prefs.edit().putInt("bm_${book.id}", nextBm).apply()
                    },
                    modifier = Modifier.testTag("reader_bookmark_btn"),
                ) {
                    Icon(
                        if (bookmarkedPage == pageIndex) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Bookmark page",
                        tint = if (bookmarkedPage == pageIndex) MaterialTheme.colorScheme.tertiary else readerTextColor,
                    )
                }
            }
        }

        // Reading list status chips + WPM indicator
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(ReadingListStatus.WANT_TO_READ, ReadingListStatus.READING, ReadingListStatus.FINISHED).forEach { st ->
                    FilterChip(
                        selected = readingStats.status == st,
                        onClick = {
                            val updated = readingStats.copy(status = st)
                            readingStats = updated
                            ReaderStateStore.saveStats(prefs, book.id, updated)
                        },
                        label = { Text(st.label, maxLines = 1) },
                    )
                }
                if (readingStats.wpm > 0) {
                    Text(
                        com.example.core.trf("~{1} WPM · {2} saved", readingStats.wpm, readingStats.wordsSaved),
                        style = MaterialTheme.typography.labelSmall,
                        color = readerTextColor.copy(alpha = 0.72f),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }

        if (!book.isBundled && !isDownloadedFull && onDownloadFullBook != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            com.example.core.tr("Reading preview excerpt. Download full public-domain edition for offline reading."),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = onDownloadFullBook, enabled = !isDownloading, modifier = Modifier.height(48.dp)) {
                            Text(com.example.core.tr(if (isDownloading) "…" else "Download"))
                        }
                    }
                }
            }
        }

        // Tap-a-word dictionary popup with live Wiktionary lookup
        if (selectedWord != null) {
            val word = selectedWord!!
            item {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                matchedVocab?.let { if (it.article.isNotBlank()) "${it.article} ${it.german}" else it.german }
                                    ?: wikiEntry?.let { if (it.genderHint.isNotBlank()) "${it.genderHint} ${it.word}" else it.word }
                                    ?: word,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onSpeak(word, null) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen")
                            }
                            TextButton(onClick = { selectedWord = null; wikiEntry = null; wikiError = null }) { Text(com.example.core.tr("Close")) }
                        }
                        if (matchedVocab != null) {
                            Text(
                                pickLocalized(supportLanguage, matchedVocab.meaningEn, matchedVocab.meaningAz, matchedVocab.meaningTr),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        if (wikiEntry != null) {
                            Text("${wikiEntry!!.partOfSpeech}: ${wikiEntry!!.definitions.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                            wikiEntry!!.examples.firstOrNull()?.let { ex ->
                                Text("e.g. $ex", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else if (wikiLoading) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(com.example.core.tr("Looking up on Wiktionary…"), style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            if (wikiError != null) {
                                Text(wikiError!!, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    wikiLoading = true
                                    wikiError = null
                                    scope.launch {
                                        GermanDictionaryClient.lookupGermanWord(word)
                                            .onSuccess { wikiEntry = it }
                                            .onFailure { wikiError = it.localizedMessage ?: "No Wiktionary entry found." }
                                        wikiLoading = false
                                    }
                                },
                                modifier = Modifier.height(48.dp).testTag("reader_wiktionary_btn"),
                            ) {
                                Text(com.example.core.tr("Lookup on Wiktionary"))
                            }
                        }
                        Button(
                            onClick = {
                                if (matchedVocab != null) onAddFlashcard(matchedVocab) else onAddCustomWordCard(word)
                                val updated = readingStats.copy(wordsSaved = readingStats.wordsSaved + 1)
                                readingStats = updated
                                ReaderStateStore.saveStats(prefs, book.id, updated)
                                selectedWord = null
                            },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(pickLocalized(supportLanguage, "Save to Flashcards", "Fleşkarta əlavə et", "Kartlara Kaydet"))
                        }
                    }
                }
            }
        }

        // Active page paragraphs with sentence highlight, bilingual gloss & highlight button
        items(currentPageParagraphs.withIndex().toList(), key = { "${book.id}_p${pageIndex}_${it.index}" }) { (pIdx, para) ->
            val paraContainsActive = activeSentenceIdx in sentences.indices && para.contains(sentences[activeSentenceIdx].take(24))
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (paraContainsActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else readerCardBg,
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        para.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { token ->
                            val cleaned = token.trim(',', '.', '!', '?', ';', ':', '"', '„', '“', '(', ')', '»', '«')
                            val isKnown = SubtitleParser.normalizeWord(cleaned) in vocabIndex
                            Text(
                                text = token,
                                fontSize = fontSizeSp.sp,
                                fontFamily = chosenFamily,
                                lineHeight = (fontSizeSp * lineSpacing).sp,
                                fontWeight = if (selectedWord == cleaned) FontWeight.Bold else FontWeight.Normal,
                                color = if (isKnown) MaterialTheme.colorScheme.primary else readerTextColor,
                                modifier = Modifier
                                    .clickable {
                                        selectedWord = cleaned.ifBlank { token }
                                        wikiEntry = null
                                        wikiError = null
                                        onSpeak(selectedWord ?: token, null)
                                    }
                                    .padding(vertical = 2.dp, horizontal = 1.dp),
                            )
                        }
                    }

                    // Bilingual inline translation gloss for this paragraph
                    translatedParagraphs[pIdx]?.let { gloss ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(gloss, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            if (translatedParagraphs.containsKey(pIdx)) {
                                translatedParagraphs.remove(pIdx)
                            } else {
                                val knownGloss = para.split(Regex("\\s+"))
                                    .mapNotNull { w ->
                                        val norm = SubtitleParser.normalizeWord(w)
                                        vocabIndex[norm]?.let { v ->
                                            "${v.german} = ${pickLocalized(supportLanguage, v.meaningEn, v.meaningAz, v.meaningTr)}"
                                        }
                                    }
                                    .distinct()
                                    .take(8)
                                translatedParagraphs[pIdx] = if (knownGloss.isNotEmpty()) {
                                    "Key words: ${knownGloss.joinToString(" · ")}"
                                } else {
                                    "Tap any word above and press 'Lookup on Wiktionary' for its full definition."
                                }
                            }
                        }) {
                            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.tr(if (translatedParagraphs.containsKey(pIdx)) "Hide gloss" else "Gloss"), style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = {
                            pendingHighlightQuote = para
                            highlightNoteInput = ""
                        }) {
                            Icon(Icons.Filled.BorderColor, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.tr("Highlight"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Pagination footer
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { if (pageIndex > 0) { pageIndex--; selectedWord = null; isFollowingAlong = false } },
                    enabled = pageIndex > 0,
                    modifier = Modifier.height(48.dp).testTag("reader_prev_page_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(com.example.core.tr("Prev"))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(com.example.core.trf("Page {1} / {2}", pageIndex + 1, pages.size), style = MaterialTheme.typography.labelLarge, color = readerTextColor)
                    if (bookmarkedPage >= 0 && bookmarkedPage != pageIndex) {
                        TextButton(onClick = { pageIndex = bookmarkedPage.coerceIn(0, pages.lastIndex) }) {
                            Text("Go to ★ p.${bookmarkedPage + 1}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Button(
                    onClick = { if (pageIndex < pages.lastIndex) { pageIndex++; selectedWord = null; isFollowingAlong = false } },
                    enabled = pageIndex < pages.lastIndex,
                    modifier = Modifier.height(48.dp).testTag("reader_next_page_btn"),
                ) {
                    Text(com.example.core.tr("Next"))
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
