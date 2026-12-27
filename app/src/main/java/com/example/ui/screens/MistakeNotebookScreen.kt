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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.MistakeEntry
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

@Composable
fun MistakeNotebookScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val prefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var mistakes by remember { mutableStateOf(LearnerExtrasStore.loadMistakes(prefs)) }
    var filter by remember { mutableStateOf("open") } // "open", "mastered", "all"

    fun update(next: List<MistakeEntry>) {
        mistakes = next
        LearnerExtrasStore.saveMistakes(prefs, next)
    }

    val shown = remember(mistakes, filter) {
        when (filter) {
            "open" -> mistakes.filter { !it.mastered }
            "mastered" -> mistakes.filter { it.mastered }
            else -> mistakes
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Mistake Notebook",
            subtitle = "${mistakes.count { !it.mastered }} to review · auto-saved from games & drills",
            onBack = onBack,
            trailing = {
                if (mistakes.any { it.mastered }) {
                    IconButton(onClick = { update(mistakes.filterNot { it.mastered }) }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear mastered mistakes")
                    }
                }
            },
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter == "open", onClick = { filter = "open" }, label = { Text("To Review (${mistakes.count { !it.mastered }})") })
                    FilterChip(selected = filter == "mastered", onClick = { filter = "mastered" }, label = { Text("Mastered (${mistakes.count { it.mastered }})") })
                    FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text(com.example.core.trf("All ({1})", mistakes.size)) })
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (mistakes.isEmpty()) "No mistakes logged yet! Misses from Article Game, Sentence Builder, and Numbers & Time will automatically appear here."
                        else "All clear in this view!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(shown, key = { it.id }) { m ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(m.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onSpeak(m.correctAnswer, 0.9f) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    update(mistakes.map { if (it.id == m.id) it.copy(mastered = !it.mastered) else it })
                                }) {
                                    Icon(
                                        if (m.mastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                        contentDescription = "Toggle mastered",
                                        tint = if (m.mastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(m.prompt, style = MaterialTheme.typography.titleSmall)
                            Text(com.example.core.trf("✗ You answered: {1}", m.wrongAnswer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            Text(com.example.core.trf("✓ Correct: {1}", m.correctAnswer), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            if (m.tip.isNotBlank()) {
                                Text(m.tip, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
