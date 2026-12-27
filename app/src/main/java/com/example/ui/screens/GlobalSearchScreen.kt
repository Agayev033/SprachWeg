package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.GrammarTopicEntity
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.extras.GermanGenderAdvisor
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.GenderBadge
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

data class GlobalToolShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val onOpen: () -> Unit,
)

@Composable
fun GlobalSearchScreen(
    lessons: List<LessonEntity>,
    vocab: List<VocabEntry>,
    grammarTopics: List<GrammarTopicEntity>,
    toolShortcuts: List<GlobalToolShortcut>,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenGrammar: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matchedTools = remember(q, toolShortcuts) {
        if (q.isBlank()) toolShortcuts.take(8)
        else toolShortcuts.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.keywords.lowercase().contains(q)
        }
    }
    val matchedLessons = remember(q, lessons) {
        if (q.isBlank()) emptyList()
        else lessons.filter {
            it.titleDe.lowercase().contains(q) || it.titleEn.lowercase().contains(q) || it.cefrLevel.lowercase().contains(q)
        }.take(8)
    }
    val matchedVocab = remember(q, vocab) {
        if (q.isBlank()) emptyList()
        else vocab.filter {
            it.german.lowercase().contains(q) || it.meaningEn.lowercase().contains(q) ||
                it.meaningAz.lowercase().contains(q) || it.meaningTr.lowercase().contains(q)
        }.take(12)
    }
    val matchedGrammar = remember(q, grammarTopics) {
        if (q.isBlank()) emptyList()
        else grammarTopics.filter {
            it.titleDe.lowercase().contains(q) || it.titleEn.lowercase().contains(q) || it.summaryEn.lowercase().contains(q)
        }.take(6)
    }
    val wordAdvisor = remember(query) { GermanGenderAdvisor.inspect(query) }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Quick Search",
            subtitle = "Jump straight to any lesson, word, grammar, or studio",
            onBack = onBack,
        )

        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(com.example.core.tr("Search 'Perfekt', 'Bahnhof', 'LingQ', 'B1'…")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("global_search_input"),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (wordAdvisor != null) {
                    item {
                        val wordDisplay = "${wordAdvisor.article} ${query.trim()}"
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth().testTag("global_search_gender_advisor"),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GenderBadge(wordAdvisor.article)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (wordAdvisor.splitParts.size > 1) {
                                            "$wordDisplay  (${wordAdvisor.splitParts.joinToString(" + ")})"
                                        } else {
                                            wordDisplay
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = wordAdvisor.confidenceNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onSpeak(wordDisplay) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak analyzed word", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                if (matchedTools.isNotEmpty()) {
                    item { SectionHeading(if (q.isBlank()) "Popular Studios" else "Studios (${matchedTools.size})") }
                    items(matchedTools, key = { "tl_${it.id}" }) { tool ->
                        EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = tool.onOpen) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(com.example.core.tr(tool.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(com.example.core.tr(tool.subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (matchedLessons.isNotEmpty()) {
                    item { SectionHeading("Lessons (${matchedLessons.size})") }
                    items(matchedLessons, key = { "ls_${it.id}" }) { lesson ->
                        EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenLesson(lesson.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CefrBadge(lesson.cefrLevel)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lesson.titleDe, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(lesson.titleEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open lesson", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (matchedVocab.isNotEmpty()) {
                    item { SectionHeading("Vocabulary (${matchedVocab.size})") }
                    items(matchedVocab, key = { "vb_${it.id}" }) { entry ->
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CefrBadge(entry.cefrLevel)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.article} ${entry.german}".trim(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(entry.meaningEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onSpeak("${entry.article} ${entry.german}".trim()) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak word", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                if (matchedGrammar.isNotEmpty()) {
                    item { SectionHeading("Grammar Topics (${matchedGrammar.size})") }
                    items(matchedGrammar, key = { "gr_${it.id}" }) { topic ->
                        EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenGrammar) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CefrBadge(topic.cefrLevel)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(topic.titleDe, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(topic.titleEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open grammar", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (q.isNotBlank() && matchedTools.isEmpty() && matchedLessons.isEmpty() && matchedVocab.isEmpty() && matchedGrammar.isEmpty()) {
                    item {
                        Text(
                            com.example.core.trf("No matches for \"{1}\". Try searching a German word, CEFR level (A1–C2), or tool name.", query),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}
