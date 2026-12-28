package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.books.BookHighlight
import com.example.data.books.ReaderStateStore
import com.example.data.books.ReaderThemePreset
import com.example.data.books.TocEntry

@Composable
fun ReaderAppearanceDialog(
    themePreset: ReaderThemePreset,
    useSerif: Boolean,
    lineSpacing: Float,
    fontSizeSp: Float,
    sleepMinutes: Int,
    readSpeed: Float,
    onThemeChange: (ReaderThemePreset) -> Unit,
    onSerifChange: (Boolean) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onSleepMinutesChange: (Int) -> Unit,
    onReadSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.tr("Reader Appearance & Audio")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(com.example.core.tr("Reading Theme"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReaderThemePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = themePreset == preset,
                            onClick = { onThemeChange(preset) },
                            label = { Text(preset.label, maxLines = 1) },
                        )
                    }
                }

                Text(com.example.core.tr("Font Family & Size"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !useSerif, onClick = { onSerifChange(false) }, label = { Text("Sans") })
                    FilterChip(selected = useSerif, onClick = { onSerifChange(true) }, label = { Text("Serif") })
                    listOf(16f to "A-", 18f to "A", 22f to "A+").forEach { (sz, lbl) ->
                        FilterChip(selected = fontSizeSp == sz, onClick = { onFontSizeChange(sz) }, label = { Text(lbl) })
                    }
                }

                Text(com.example.core.tr("Line Spacing"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.25f to "Compact", 1.5f to "Normal", 1.85f to "Relaxed").forEach { (sp, lbl) ->
                        FilterChip(selected = lineSpacing == sp, onClick = { onLineSpacingChange(sp) }, label = { Text(lbl) })
                    }
                }

                Text(com.example.core.tr("Read-Aloud Speed & Sleep Timer"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.7f to "0.7x", 0.85f to "0.85x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (spd, lbl) ->
                        FilterChip(selected = readSpeed == spd, onClick = { onReadSpeedChange(spd) }, label = { Text(lbl) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Off", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (m, lbl) ->
                        FilterChip(selected = sleepMinutes == m, onClick = { onSleepMinutesChange(m) }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(com.example.core.tr("Done")) } },
    )
}

@Composable
fun ReaderTocDialog(
    entries: List<TocEntry>,
    currentPage: Int,
    totalPages: Int,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.tr("Table of Contents")) },
        text = {
            if (entries.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        com.example.core.tr("No explicit chapter headings detected in this book. Jump directly to start, middle, or end:"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = currentPage == 0, onClick = { onJumpToPage(0); onDismiss() }, label = { Text(com.example.core.tr("Start")) })
                        FilterChip(selected = false, onClick = { onJumpToPage(totalPages / 2); onDismiss() }, label = { Text(com.example.core.tr("Middle")) })
                        FilterChip(selected = currentPage == totalPages - 1, onClick = { onJumpToPage((totalPages - 1).coerceAtLeast(0)); onDismiss() }, label = { Text(com.example.core.tr("End")) })
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(entries) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToPage(entry.pageIndex); onDismiss() }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                com.example.core.tr(entry.title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (entry.pageIndex == currentPage) FontWeight.Bold else FontWeight.Normal,
                                color = if (entry.pageIndex == currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text("p.${entry.pageIndex + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(com.example.core.tr("Close")) } },
    )
}

@Composable
fun ReaderInBookSearchDialog(
    pages: List<List<String>>,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query, pages) { ReaderStateStore.searchInsidePages(pages, query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.tr("Search Inside Book")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(com.example.core.tr("Find word or phrase…")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (query.length >= 2) {
                    Text(com.example.core.trf("{1} page(s) matched", matches.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(matches) { (pageIdx, snippet) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            onClick = { onJumpToPage(pageIdx); onDismiss() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(com.example.core.trf("Page {1}", pageIdx + 1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(snippet, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(com.example.core.tr("Close")) } },
    )
}

@Composable
fun ReaderHighlightsDialog(
    highlights: List<BookHighlight>,
    onJumpToPage: (Int) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.trf("Highlights & Notes ({1})", highlights.size)) },
        text = {
            if (highlights.isEmpty()) {
                Text(com.example.core.tr("Tap the Highlight icon next to any paragraph while reading to save favorite quotes and notes."), style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(highlights, key = { it.id }) { h ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            onClick = { onJumpToPage(h.pageIndex); onDismiss() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(com.example.core.trf("Page {1}", h.pageIndex + 1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("“${h.quote.take(160)}”", style = MaterialTheme.typography.bodySmall)
                                    if (h.note.isNotBlank()) {
                                        Text(com.example.core.trf("Note: {1}", h.note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDelete(h.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete highlight")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(com.example.core.tr("Close")) } },
    )
}
