package com.example.ui.screens

import com.example.core.tr
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.VocabEntry
import com.example.data.dictionary.GermanDictionaryClient
import com.example.data.dictionary.WiktionaryEntry
import com.example.data.downloads.SubtitleParser
import com.example.data.news.GermanNewsRepository
import com.example.data.news.NewsArticleItem
import com.example.data.news.NewsFeedSource
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GermanNewsScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onAddFlashcard: (VocabEntry) -> Unit,
    onAddCustomWordCard: (String) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vocabIndex = remember(vocab) { vocab.associateBy { SubtitleParser.normalizeWord(it.german) } }

    var selectedSource by remember { mutableStateOf(NewsFeedSource.DW_SLOW) }
    var articles by remember { mutableStateOf<List<NewsArticleItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var selectedWord by remember { mutableStateOf<String?>(null) }
    var wikiEntry by remember { mutableStateOf<WiktionaryEntry?>(null) }
    var wikiLoading by remember { mutableStateOf(false) }
    val matchedVocab = remember(selectedWord, vocabIndex) {
        selectedWord?.let { vocabIndex[SubtitleParser.normalizeWord(it)] }
    }

    fun loadFeed(source: NewsFeedSource) {
        selectedSource = source
        isLoading = true
        errorMsg = null
        scope.launch {
            GermanNewsRepository.fetchFeed(source)
                .onSuccess { articles = it }
                .onFailure { errorMsg = it.localizedMessage ?: "Could not load news feed." }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadFeed(NewsFeedSource.DW_SLOW) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = pickLocalized(supportLanguage, "German News Reader", "Alman Xəbərləri", "Almanca Haber Okuyucu"),
            subtitle = "DW Langsam, Tagesschau & tap-a-word lookup",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { loadFeed(selectedSource) }, modifier = Modifier.testTag("news_refresh_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh news")
                }
            },
        )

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
                    NewsFeedSource.entries.forEach { src ->
                        FilterChip(
                            selected = selectedSource == src,
                            onClick = { loadFeed(src) },
                            label = { Text(src.label) },
                            modifier = Modifier.testTag("news_source_${src.id}"),
                        )
                    }
                }
            }

            if (selectedWord != null) {
                val w = selectedWord!!
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    matchedVocab?.let { if (it.article.isNotBlank()) "${it.article} ${it.german}" else it.german }
                                        ?: wikiEntry?.let { if (it.genderHint.isNotBlank()) "${it.genderHint} ${it.word}" else it.word }
                                        ?: w,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onSpeak(w, 0.85f) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen")
                                }
                                TextButton(onClick = { selectedWord = null; wikiEntry = null }) { Text(tr("Close")) }
                            }
                            if (matchedVocab != null) {
                                Text(pickLocalized(supportLanguage, matchedVocab.meaningEn, matchedVocab.meaningAz, matchedVocab.meaningTr), style = MaterialTheme.typography.bodySmall)
                            }
                            if (wikiEntry != null) {
                                Text("${wikiEntry!!.partOfSpeech}: ${wikiEntry!!.definitions.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                            } else if (wikiLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        wikiLoading = true
                                        scope.launch {
                                            GermanDictionaryClient.lookupGermanWord(w).onSuccess { wikiEntry = it }
                                            wikiLoading = false
                                        }
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) { Text(tr("Wiktionary Definition")) }
                            }
                            Button(
                                onClick = {
                                    if (matchedVocab != null) onAddFlashcard(matchedVocab) else onAddCustomWordCard(w)
                                    selectedWord = null
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Save to Flashcards"))
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("Loading German headlines…"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (errorMsg != null) {
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { loadFeed(selectedSource) }) { Text(tr("Retry")) }
                        }
                    }
                }
            } else {
                items(articles, key = { it.id }) { item ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(item.cefrLevel)
                                Text(item.sourceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                if (item.pubDate.isNotBlank()) {
                                    Text(item.pubDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(com.example.core.tr(item.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                item.summary.split(Regex("\\s+")).filter { it.isNotBlank() }.take(70).forEach { token ->
                                    val clean = token.trim(',', '.', '!', '?', ';', ':', '"', '„', '“', '(', ')')
                                    val known = SubtitleParser.normalizeWord(clean) in vocabIndex
                                    Text(
                                        text = token,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (known) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable {
                                            selectedWord = clean
                                            wikiEntry = null
                                            onSpeak(clean, 0.9f)
                                        },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSpeak("${item.title}. ${item.summary}", 0.8f) }, modifier = Modifier.height(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("0.8x Read"))
                                }
                                if (item.link.startsWith("https://") || item.link.startsWith("http://")) {
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                com.example.ui.WebActivity.open(context, item.link)
                                            }
                                        },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(com.example.core.tr("Open"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
