package com.example.ui.screens

import com.example.core.tr
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.books.BookLibraryRepository
import com.example.data.books.BookReadingStats
import com.example.data.books.BookSearchSource
import com.example.data.books.CustomOpdsFeed
import com.example.data.books.DownloadedBookMeta
import com.example.data.books.GermanBook
import com.example.data.books.GermanCefrEstimator
import com.example.data.books.ReaderStateStore
import com.example.data.books.ReadingListStatus
import com.example.data.books.SeedGermanBooks
import com.example.data.database.VocabEntry
import com.example.data.downloads.SubtitleParser
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.launch

@Composable
fun GradedReaderScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    downloadedBooks: List<DownloadedBookMeta>,
    downloadingBookId: String?,
    searchResults: List<GermanBook>,
    searchBusy: Boolean,
    searchError: String?,
    onSearchBooks: (String, BookSearchSource) -> Unit,
    onDownloadBook: (GermanBook) -> Unit,
    onDeleteDownloadedBook: (String) -> Unit,
    onImportLocalBookUri: (Uri, String) -> Unit,
    loadBookText: suspend (GermanBook) -> String,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onAddFlashcard: (VocabEntry) -> Unit,
    onAddCustomWordCard: (String) -> Unit,
    onOpenCheatSheet: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val prefs = remember(context) { context.getSharedPreferences("sprachweg_reader", Context.MODE_PRIVATE) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Tiers, 1 = Find Books, 2 = My Shelf
    var selectedTierFilter by remember { mutableStateOf("ALL") }
    var searchTierFilter by remember { mutableStateOf("ALL") }
    var shelfStatusFilter by remember { mutableStateOf<ReadingListStatus?>(null) }
    var selectedSource by remember { mutableStateOf(BookSearchSource.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    var customFeeds by remember { mutableStateOf(ReaderStateStore.loadCustomOpdsFeeds(prefs)) }
    var showAddOpdsDialog by remember { mutableStateOf(false) }
    var newOpdsName by remember { mutableStateOf("") }
    var newOpdsUrl by remember { mutableStateOf("") }
    var activeCustomFeedId by remember { mutableStateOf<String?>(null) }
    var customOpdsResults by remember { mutableStateOf<List<GermanBook>>(emptyList()) }
    var customOpdsBusy by remember { mutableStateOf(false) }
    var customOpdsError by remember { mutableStateOf<String?>(null) }

    var activeBook by remember { mutableStateOf<GermanBook?>(null) }
    var activeBookText by remember { mutableStateOf("") }
    var loadingBookText by remember { mutableStateOf(false) }

    BackHandler {
        if (activeBook != null) {
            activeBook = null
            activeBookText = ""
        } else {
            onBack()
        }
    }

    val downloadedIds = remember(downloadedBooks) { downloadedBooks.map { it.id }.toSet() }
    val downloadedById = remember(downloadedBooks) { downloadedBooks.associateBy { it.id } }
    val vocabIndex = remember(vocab) { vocab.associateBy { SubtitleParser.normalizeWord(it.german) } }

    LaunchedEffect(activeBook?.id, downloadedIds) {
        val b = activeBook ?: return@LaunchedEffect
        loadingBookText = true
        activeBookText = loadBookText(b)
        loadingBookText = false
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            var name = "Imported Book"
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
                }
            }
            val resolvedName = name
            onImportLocalBookUri(uri, resolvedName)
            activeTab = 2
        }
    }

    fun openBook(book: GermanBook) {
        activeBook = book
        loadingBookText = true
        scope.launch {
            activeBookText = loadBookText(book)
            loadingBookText = false
        }
    }

    if (showAddOpdsDialog) {
        AlertDialog(
            onDismissRequest = { showAddOpdsDialog = false },
            title = { Text(tr("Add Custom OPDS Feed")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        com.example.core.tr("Paste any public/legal Atom OPDS catalog URL (e.g. a university or personal Calibre feed)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newOpdsName,
                        onValueChange = { newOpdsName = it },
                        label = { Text(tr("Feed name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("opds_name_input"),
                    )
                    OutlinedTextField(
                        value = newOpdsUrl,
                        onValueChange = { newOpdsUrl = it },
                        label = { Text(tr("https://… OPDS URL")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("opds_url_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = newOpdsUrl.trim()
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            val feed = CustomOpdsFeed(
                                id = "opds_${System.currentTimeMillis()}",
                                name = newOpdsName.trim().ifBlank { url.substringAfter("://").substringBefore("/") },
                                url = url,
                            )
                            val updated = customFeeds + feed
                            customFeeds = updated
                            ReaderStateStore.saveCustomOpdsFeeds(prefs, updated)
                            newOpdsName = ""
                            newOpdsUrl = ""
                            showAddOpdsDialog = false
                            activeCustomFeedId = feed.id
                            customOpdsBusy = true
                            customOpdsError = null
                            scope.launch {
                                ReaderStateStore.fetchCustomOpdsBooks(feed.url)
                                    .onSuccess { customOpdsResults = it }
                                    .onFailure { customOpdsError = it.localizedMessage ?: "Failed to load OPDS feed." }
                                customOpdsBusy = false
                            }
                        }
                    },
                    enabled = newOpdsUrl.trim().startsWith("http"),
                ) { Text(tr("Save & Load")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddOpdsDialog = false }) { Text(tr("Cancel")) }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = activeBook?.title ?: pickLocalized(supportLanguage, "Book Library & Reader", "Kitabxana və Oxu", "Kitaplık ve Okuma"),
            subtitle = if (activeBook != null) {
                "${activeBook!!.author} · Tap any word to translate & save"
            } else {
                pickLocalized(
                    supportLanguage,
                    "A0–C2 tiered German books, search & offline downloads",
                    "A0–C2 səviyyəli kitablar, axtarış və oflayn yükləmə",
                    "A0–C2 seviyeli kitaplar, arama ve çevrimdışı indirme",
                )
            },
            onBack = {
                if (activeBook != null) {
                    activeBook = null
                    activeBookText = ""
                } else {
                    onBack()
                }
            },
            trailing = {
                IconButton(onClick = onOpenCheatSheet, modifier = Modifier.testTag("reader_cheat_sheet_btn")) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Grammar cheat sheet")
                }
            },
        )

        if (activeBook != null) {
            if (loadingBookText) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text(tr("Opening book…"), style = MaterialTheme.typography.bodySmall)
                }
            } else {
                val b = activeBook!!
                BookReaderView(
                    book = b,
                    rawText = activeBookText,
                    isDownloadedFull = b.id in downloadedIds,
                    prefs = prefs,
                    vocabIndex = vocabIndex,
                    supportLanguage = supportLanguage,
                    onSpeak = onSpeak,
                    onAddFlashcard = onAddFlashcard,
                    onAddCustomWordCard = onAddCustomWordCard,
                    onDownloadFullBook = if (!b.isBundled && b.downloadUrl.isNotBlank() && b.id !in downloadedIds) {
                        { onDownloadBook(b) }
                    } else null,
                    isDownloading = downloadingBookId == b.id,
                )
            }
            return@Column
        }

        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(pickLocalized(supportLanguage, "Tiers A0–C2", "Səviyyə A0–C2", "Seviye A0–C2"), maxLines = 1) },
                modifier = Modifier.testTag("reader_tab_tiers"),
            )
            Tab(
                selected = activeTab == 1,
                onClick = {
                    activeTab = 1
                    if (searchResults.isEmpty() && !searchBusy) onSearchBooks("", selectedSource)
                },
                text = { Text(pickLocalized(supportLanguage, "Find Books", "Kitab tap", "Kitap Bul"), maxLines = 1) },
                modifier = Modifier.testTag("reader_tab_search"),
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = {
                    val count = downloadedBooks.size + SeedGermanBooks.allBooks.count { it.isBundled }
                    Text(pickLocalized(supportLanguage, "Shelf ($count)", "Rəf ($count)", "Raf ($count)"), maxLines = 1)
                },
                modifier = Modifier.testTag("reader_tab_shelf"),
            )
        }

        when (activeTab) {
            0 -> {
                val tiersToShow = remember(selectedTierFilter) {
                    val grouped = SeedGermanBooks.booksByTier()
                    if (selectedTierFilter == "ALL") grouped else grouped.filter { it.first.code == selectedTierFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selectedTierFilter == "ALL",
                                onClick = { selectedTierFilter = "ALL" },
                                label = { Text(tr("All (A0–C2)")) },
                            )
                            SeedGermanBooks.tiers.forEach { tier ->
                                FilterChip(
                                    selected = selectedTierFilter == tier.code,
                                    onClick = { selectedTierFilter = tier.code },
                                    label = { Text(tier.code) },
                                    modifier = Modifier.testTag("reader_tier_chip_${tier.code}"),
                                )
                            }
                        }
                    }

                    tiersToShow.forEach { (tier, books) ->
                        item(key = "tier_header_${tier.code}") {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CefrBadge(tier.code)
                                    Text(
                                        pickLocalized(supportLanguage, tier.labelEn, tier.labelAz, tier.labelTr),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    tier.descriptionEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(books, key = { "tier_${it.id}" }) { book ->
                            val dl = downloadedById[book.id]
                            BookCatalogCard(
                                book = if (dl != null) book.copy(cefrLevel = dl.cefrLevel, levelSource = dl.levelSource) else book,
                                supportLanguage = supportLanguage,
                                isDownloaded = dl != null,
                                isDownloading = downloadingBookId == book.id,
                                savedPage = prefs.getInt("page_${book.id}", 0),
                                sizeBytes = dl?.sizeBytes,
                                onRead = { openBook(if (dl != null) book.copy(cefrLevel = dl.cefrLevel, levelSource = dl.levelSource) else book) },
                                onDownload = { onDownloadBook(book) },
                                onDelete = { onDeleteDownloadedBook(book.id) },
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }

            1 -> {
                val activeSourceList = if (activeCustomFeedId != null) customOpdsResults else searchResults
                val activeBusy = if (activeCustomFeedId != null) customOpdsBusy else searchBusy
                val activeErr = if (activeCustomFeedId != null) customOpdsError else searchError
                val filteredResults = remember(activeSourceList, searchTierFilter) {
                    if (searchTierFilter == "ALL") activeSourceList
                    else activeSourceList.filter { it.cefrLevel.equals(searchTierFilter, ignoreCase = true) }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        keyboard?.hide()
                                        activeCustomFeedId = null
                                        onSearchBooks(searchQuery, selectedSource)
                                    }),
                                    placeholder = {
                                        Text(pickLocalized(supportLanguage, "Search German books (e.g. Kafka, Märchen)", "Alman kitab axtar (Kafka, Märchen)", "Almanca kitap ara (Kafka, Märchen)"))
                                    },
                                    modifier = Modifier.weight(1f).testTag("reader_search_input"),
                                )
                                Button(
                                    onClick = {
                                        keyboard?.hide()
                                        activeCustomFeedId = null
                                        onSearchBooks(searchQuery, selectedSource)
                                    },
                                    enabled = !activeBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(54.dp).testTag("reader_search_btn"),
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = "Search books")
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BookSearchSource.entries.forEach { src ->
                                    FilterChip(
                                        selected = activeCustomFeedId == null && selectedSource == src,
                                        onClick = {
                                            activeCustomFeedId = null
                                            selectedSource = src
                                            onSearchBooks(searchQuery, src)
                                        },
                                        label = { Text(src.label) },
                                        modifier = Modifier.testTag("reader_source_chip_${src.id}"),
                                    )
                                }
                                customFeeds.forEach { feed ->
                                    FilterChip(
                                        selected = activeCustomFeedId == feed.id,
                                        onClick = {
                                            activeCustomFeedId = feed.id
                                            customOpdsBusy = true
                                            customOpdsError = null
                                            scope.launch {
                                                ReaderStateStore.fetchCustomOpdsBooks(feed.url)
                                                    .onSuccess { customOpdsResults = it }
                                                    .onFailure { customOpdsError = it.localizedMessage ?: "Failed to load OPDS feed." }
                                                customOpdsBusy = false
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.Filled.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(feed.name, maxLines = 1) },
                                    )
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = { showAddOpdsDialog = true },
                                    leadingIcon = { Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(tr("+ OPDS Feed")) },
                                    modifier = Modifier.testTag("reader_add_opds_chip"),
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("Märchen", "Kafka", "Goethe", "Hesse", "Storm", "Fabeln", "Philosophie").forEach { topic ->
                                    FilterChip(
                                        selected = activeCustomFeedId == null && searchQuery.equals(topic, ignoreCase = true),
                                        onClick = {
                                            activeCustomFeedId = null
                                            searchQuery = topic
                                            searchTierFilter = "ALL"
                                            onSearchBooks(topic, selectedSource)
                                        },
                                        label = { Text(topic) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("ALL", "A1", "A2", "B1", "B2", "C1", "C2").forEach { lvl ->
                                    FilterChip(
                                        selected = searchTierFilter == lvl,
                                        onClick = { searchTierFilter = lvl },
                                        label = { Text(com.example.core.tr(if (lvl == "ALL") "All levels" else lvl)) },
                                    )
                                }
                            }
                            Text(
                                com.example.core.tr("Searching legal public-domain German libraries (Gutenberg, Internet Archive, Open Library, Wikisource DE) or your saved OPDS feeds. Cover badge shows curated or estimated (~) CEFR level."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (activeBusy) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(com.example.core.tr(if (activeCustomFeedId != null) "Loading OPDS feed…" else "Searching ${selectedSource.label}…"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else if (activeErr != null) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(activeErr, style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = {
                                        val feed = customFeeds.firstOrNull { it.id == activeCustomFeedId }
                                        if (feed != null) {
                                            customOpdsBusy = true
                                            customOpdsError = null
                                            scope.launch {
                                                ReaderStateStore.fetchCustomOpdsBooks(feed.url)
                                                    .onSuccess { customOpdsResults = it }
                                                    .onFailure { customOpdsError = it.localizedMessage ?: "Failed to load OPDS feed." }
                                                customOpdsBusy = false
                                            }
                                        } else {
                                            onSearchBooks(searchQuery, selectedSource)
                                        }
                                    }) { Text(tr("Retry")) }
                                }
                            }
                        }
                    } else if (filteredResults.isEmpty()) {
                        item {
                            Text(
                                if (activeSourceList.isNotEmpty() && searchTierFilter != "ALL") {
                                    "No results at level $searchTierFilter for this search. Tap 'All levels' to see all ${activeSourceList.size} books."
                                } else {
                                    "No German books matched yet. Try a topic chip above or tap Search for popular classics."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(filteredResults, key = { "search_${it.id}" }) { book ->
                            val dl = downloadedById[book.id]
                            val effective = if (dl != null) book.copy(cefrLevel = dl.cefrLevel, levelSource = dl.levelSource) else book
                            BookCatalogCard(
                                book = effective,
                                supportLanguage = supportLanguage,
                                isDownloaded = dl != null,
                                isDownloading = downloadingBookId == book.id,
                                savedPage = prefs.getInt("page_${book.id}", 0),
                                sizeBytes = dl?.sizeBytes,
                                stats = ReaderStateStore.loadStats(prefs, book.id),
                                onRead = {
                                    if (dl != null) openBook(effective) else onDownloadBook(effective)
                                },
                                onDownload = { onDownloadBook(effective) },
                                onDelete = { onDeleteDownloadedBook(book.id) },
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }

            else -> {
                val builtInBooks = remember { SeedGermanBooks.allBooks.filter { it.isBundled } }
                val catalogMap = remember { SeedGermanBooks.allBooks.associateBy { it.id } }
                val filteredDownloaded = remember(downloadedBooks, shelfStatusFilter) {
                    if (shelfStatusFilter == null) downloadedBooks
                    else downloadedBooks.filter { ReaderStateStore.loadStats(prefs, it.id).status == shelfStatusFilter }
                }
                val filteredBuiltIn = remember(builtInBooks, shelfStatusFilter) {
                    if (shelfStatusFilter == null) builtInBooks
                    else builtInBooks.filter { ReaderStateStore.loadStats(prefs, it.id).status == shelfStatusFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Button(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf("application/epub+zip", "application/pdf", "text/*", "*/*")
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reader_import_txt_btn"),
                        ) {
                            Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(pickLocalized(supportLanguage, "Import local .epub / .pdf / .txt book", "Lokal .epub / .pdf / .txt idxal et", "Yerel .epub / .pdf / .txt içe aktar"))
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = shelfStatusFilter == null,
                                onClick = { shelfStatusFilter = null },
                                label = { Text(com.example.core.tr("All")) },
                                modifier = Modifier.testTag("shelf_filter_all"),
                            )
                            listOf(
                                ReadingListStatus.WANT_TO_READ,
                                ReadingListStatus.READING,
                                ReadingListStatus.FINISHED,
                            ).forEach { st ->
                                FilterChip(
                                    selected = shelfStatusFilter == st,
                                    onClick = { shelfStatusFilter = st },
                                    label = { Text(st.label) },
                                    modifier = Modifier.testTag("shelf_filter_${st.key}"),
                                )
                            }
                        }
                    }

                    if (filteredDownloaded.isNotEmpty()) {
                        item {
                            Text(
                                pickLocalized(supportLanguage, "Downloaded & Imported (${filteredDownloaded.size})", "Yüklənmiş və idxal (${filteredDownloaded.size})", "İndirilen ve İçe Aktarılan (${filteredDownloaded.size})"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(filteredDownloaded, key = { "dl_${it.id}" }) { meta ->
                            val resolved = catalogMap[meta.id]?.copy(
                                cefrLevel = meta.cefrLevel,
                                levelSource = meta.levelSource,
                                coverUrl = meta.coverUrl.ifBlank { catalogMap[meta.id]?.coverUrl.orEmpty() },
                            ) ?: GermanBook(
                                id = meta.id,
                                title = meta.title,
                                author = meta.author,
                                cefrLevel = meta.cefrLevel,
                                tierOrder = SeedGermanBooks.tierOrderOf(meta.cefrLevel),
                                summaryEn = "${meta.sourceLabel} · ${BookLibraryRepository.formatFileSize(meta.sizeBytes)}",
                                summaryAz = "${meta.sourceLabel} · ${BookLibraryRepository.formatFileSize(meta.sizeBytes)}",
                                summaryTr = "${meta.sourceLabel} · ${BookLibraryRepository.formatFileSize(meta.sizeBytes)}",
                                sourceLabel = meta.sourceLabel,
                                gutenbergId = meta.gutenbergId,
                                coverUrl = meta.coverUrl,
                                levelSource = meta.levelSource,
                                isBundled = false,
                            )
                            BookCatalogCard(
                                book = resolved,
                                supportLanguage = supportLanguage,
                                isDownloaded = true,
                                isDownloading = false,
                                savedPage = prefs.getInt("page_${resolved.id}", 0),
                                sizeBytes = meta.sizeBytes,
                                stats = ReaderStateStore.loadStats(prefs, resolved.id),
                                onRead = { openBook(resolved) },
                                onDownload = {},
                                onDelete = { onDeleteDownloadedBook(resolved.id) },
                            )
                        }
                    }

                    if (filteredBuiltIn.isNotEmpty()) {
                        item {
                            Text(
                                pickLocalized(supportLanguage, "Built-in Graded Readers (Offline)", "Daxili səviyyəli kitablar (Oflayn)", "Yerleşik Dereceli Kitaplar (Çevrimdışı)"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(filteredBuiltIn, key = { "builtin_${it.id}" }) { book ->
                            BookCatalogCard(
                                book = book,
                                supportLanguage = supportLanguage,
                                isDownloaded = false,
                                isDownloading = false,
                                savedPage = prefs.getInt("page_${book.id}", 0),
                                sizeBytes = null,
                                stats = ReaderStateStore.loadStats(prefs, book.id),
                                onRead = { openBook(book) },
                                onDownload = {},
                                onDelete = {},
                            )
                        }
                    } else if (filteredDownloaded.isEmpty()) {
                        item {
                            Text(
                                com.example.core.trf("No books marked '{1}' yet. Open any book and tap a Reading List chip at the top.", shelfStatusFilter?.label.orEmpty()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun BookCatalogCard(
    book: GermanBook,
    supportLanguage: SupportLanguage,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    savedPage: Int,
    sizeBytes: Long?,
    stats: BookReadingStats? = null,
    onRead: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    val canDownload = !book.isBundled && !isDownloaded && book.downloadUrl.isNotBlank()
    val levelTag = GermanCefrEstimator.shortSourceLabel(book.levelSource)

    EditorialCard(
        modifier = Modifier.fillMaxWidth().testTag("book_card_${book.id}"),
        onClick = { if (book.isBundled || isDownloaded || book.bundledChapters.isNotEmpty()) onRead() else onDownload() },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            BookCoverWithLevelBadge(
                title = book.title,
                author = book.author,
                cefrLevel = book.cefrLevel,
                levelSource = book.levelSource,
                coverUrl = book.coverUrl,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        com.example.core.tr(book.title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isDownloaded) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Downloaded", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    } else if (savedPage > 0) {
                        Icon(Icons.Filled.Bookmark, contentDescription = "In progress", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    "${book.author} · ${book.cefrLevel} $levelTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    pickLocalized(supportLanguage, book.summaryEn, book.summaryAz, book.summaryTr),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        buildString {
                            append(if (book.isBundled) "Offline" else if (isDownloaded) "Saved" else book.wordCountHint.ifBlank { "eBook" })
                            if (sizeBytes != null && sizeBytes > 0L) append(" · ${BookLibraryRepository.formatFileSize(sizeBytes)}")
                            if (savedPage > 0) append(" · p.${savedPage + 1}")
                            if (stats != null && stats.status != ReadingListStatus.NONE) append(" · ${stats.status.label}")
                            if (stats != null && stats.wpm > 0) append(" · ~${stats.wpm} WPM")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDownloaded || book.isBundled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isDownloaded) {
                            IconButton(onClick = onDelete, modifier = Modifier.testTag("book_delete_${book.id}")) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete downloaded book", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (canDownload) {
                            OutlinedButton(
                                onClick = onDownload,
                                enabled = !isDownloading,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(48.dp).testTag("book_download_${book.id}"),
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Get"))
                                }
                            }
                        }
                        if (book.isBundled || isDownloaded || book.bundledChapters.isNotEmpty()) {
                            Button(
                                onClick = onRead,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.height(48.dp).testTag("book_read_${book.id}"),
                            ) {
                                Text(com.example.core.tr(if (book.isBundled || isDownloaded) "Read" else "Preview"))
                            }
                        }
                    }
                }
            }
        }
    }
}
