package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.GrammarTopicEntity
import com.example.data.preferences.UserSettings
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

@Composable
fun GrammarCenterScreen(
    topics: List<GrammarTopicEntity>,
    settings: UserSettings,
    onBack: () -> Unit,
    onToggleBookmark: (String, Boolean) -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    var query by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf("ALL") }
    var expandedId by remember { mutableStateOf<String?>(topics.firstOrNull()?.id) }

    val filtered = remember(topics, query, levelFilter) {
        topics.filter { t ->
            val matchLevel = levelFilter == "ALL" || t.cefrLevel == levelFilter
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                t.titleDe.lowercase().contains(q) ||
                t.titleEn.lowercase().contains(q) ||
                t.titleAz.lowercase().contains(q) ||
                t.titleTr.lowercase().contains(q) ||
                t.category.lowercase().contains(q)
            matchLevel && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.grammarCenterTitle,
            subtitle = pickLocalized(support, "Interactive tables • EN / AZ / TR", "İnteraktiv cədvəllər • AZ / EN / TR", "İnteraktif tablolar • TR / EN / AZ"),
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(pickLocalized(support, "Search articles, cases, Perfekt, Konjunktiv...", "Artikl, hal, Perfekt, Konjunktiv axtar...", "Artikel, hal, Perfekt, Konjunktiv ara...")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("ALL", "A1", "A2", "B1", "B2", "C1", "C2").forEach { lvl ->
                        FilterChip(
                            selected = levelFilter == lvl,
                            onClick = { levelFilter = lvl },
                            label = { Text(if (lvl == "ALL") strings.allLabel else lvl) },
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { topic ->
                val expanded = expandedId == topic.id
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { expandedId = if (expanded) null else topic.id },
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CefrBadge(topic.cefrLevel)
                                    Text(CourseLocalization.grammarCategory(topic.category, support), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(topic.titleDe, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    pickLocalized(support, topic.titleEn, topic.titleAz, topic.titleTr),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onToggleBookmark(topic.id, topic.isBookmarked) }) {
                                Icon(
                                    imageVector = if (topic.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = strings.bookmarkLabel,
                                    tint = if (topic.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            pickLocalized(support, topic.summaryEn, topic.summaryAz, topic.summaryTr),
                            style = MaterialTheme.typography.bodyMedium,
                        )

                        if (expanded) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                pickLocalized(support, topic.rulesEn, topic.rulesAz, topic.rulesTr),
                                style = MaterialTheme.typography.bodyMedium,
                            )

                            if (topic.conjugationRows.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(CourseLocalization.grammarTableTitle(topic.conjugationTitle, support), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        topic.conjugationRows.lines().filter { it.isNotBlank() }.forEach { line ->
                                            val cols = line.split("|")
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                cols.forEachIndexed { idx, cell ->
                                                    Text(
                                                        text = CourseLocalization.grammarTableCell(cell, support),
                                                        style = if (idx == 0) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                                                        color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text(pickLocalized(support, "Examples", "Nümunələr", "Örnekler"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            topic.examplesFormatted.lines().filter { it.isNotBlank() }.forEach { line ->
                                val parts = line.split("||").map { it.trim() }
                                if (parts.size >= 4) {
                                    Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                        Text(parts[0], style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            when (support) {
                                                com.example.core.SupportLanguage.EN -> parts[1]
                                                com.example.core.SupportLanguage.AZ -> parts[2]
                                                com.example.core.SupportLanguage.TR -> parts[3]
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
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
