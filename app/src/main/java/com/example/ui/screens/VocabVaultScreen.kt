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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenderBadge
import com.example.ui.components.SubScreenHeader

@Composable
fun VocabVaultScreen(
    entries: List<VocabEntry>,
    settings: UserSettings,
    onBack: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onAddFlashcard: (VocabEntry) -> Unit,
    onSpeak: (String) -> Unit,
    onImportJson: (String) -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var noteTarget by remember { mutableStateOf<VocabEntry?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    val filtered = remember(entries, query, filter) {
        val q = query.trim().lowercase()
        entries.filter { v ->
            val levelOk = when (filter) {
                "ALL" -> true
                "FAV" -> v.isFavorite
                else -> v.cefrLevel == filter
            }
            val queryOk = q.isEmpty() ||
                v.german.lowercase().contains(q) ||
                v.meaningEn.lowercase().contains(q) ||
                v.meaningAz.lowercase().contains(q) ||
                v.meaningTr.lowercase().contains(q) ||
                v.category.lowercase().contains(q)
            levelOk && queryOk
        }
    }

    if (noteTarget != null) {
        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text(com.example.core.trf("Note · {1}", noteTarget!!.german)) },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text(com.example.core.tr("Personal memory cue or example")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveNote(noteTarget!!.id, noteDraft)
                    noteTarget = null
                }) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { noteTarget = null }) { Text(strings.cancelLabel) }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(com.example.core.tr("Import Vocabulary JSON")) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("[{\"german\":\"Freiheit\",\"article\":\"die\",\"meaningEn\":\"freedom\"}]") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onImportJson(importText)
                    showImportDialog = false
                    importText = ""
                }) { Text(com.example.core.tr("Import")) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(strings.cancelLabel) }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.vocabVaultTitle,
            subtitle = "${filtered.size} / ${entries.size} · ${strings.quickOffline}",
            onBack = onBack,
            trailing = {
                TextButton(onClick = { showImportDialog = true }) { Text(pickLocalized(support, "Import", "İdxal", "İçe aktar")) }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter == "ALL", onClick = { filter = "ALL" }, label = { Text(strings.allLabel) })
                    FilterChip(selected = filter == "FAV", onClick = { filter = "FAV" }, label = { Text(strings.statsFavorites) })
                    CefrLevel.entries.forEach { lvl ->
                        FilterChip(selected = filter == lvl.code, onClick = { filter = lvl.code }, label = { Text(lvl.code) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Search,
                        title = strings.emptyResults,
                        subtitle = "Try clearing the search query or switching CEFR level filters.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { v ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    GenderBadge(v.article)
                                    Text(v.german, style = MaterialTheme.typography.headlineMedium)
                                    CefrBadge(v.cefrLevel)
                                }
                                IconButton(onClick = { onToggleFavorite(v.id, v.isFavorite) }) {
                                    Icon(
                                        if (v.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (v.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { noteTarget = v; noteDraft = v.personalNote }) {
                                    Icon(Icons.Filled.NoteAlt, contentDescription = "Personal note")
                                }
                                IconButton(onClick = { onAddFlashcard(v) }) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = "Add to flashcards")
                                }
                            }
                            Text(
                                "${v.ipa} · ${v.category}${if (v.plural.isNotBlank()) " · pl. ${v.plural}" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                pickLocalized(support, v.meaningEn, v.meaningAz, v.meaningTr),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "EN: ${v.meaningEn}  •  AZ: ${v.meaningAz}  •  TR: ${v.meaningTr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (v.verbForms.isNotBlank()) {
                                Text(v.verbForms, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            }
                            if (v.commonMistake.isNotBlank()) {
                                Text(com.example.core.trf("Note: {1}", v.commonMistake), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            if (v.personalNote.isNotBlank()) {
                                Text(com.example.core.trf("My note: {1}", v.personalNote), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.exampleDe, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        pickLocalized(support, v.exampleEn, v.exampleAz, v.exampleTr),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AudioChipButton(strings.playAudio, onClick = {
                                    onSpeak(if (v.article.isNotBlank()) "${v.article} ${v.german}" else v.german)
                                })
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
