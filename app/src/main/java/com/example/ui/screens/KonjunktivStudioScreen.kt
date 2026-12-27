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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class KonjExample(val mode: String, val label: String, val german: String, val meaning: String)

private val konjExamples = listOf(
    KonjExample("Konjunktiv II", "Polite request", "Könnten Sie mir bitte helfen?", "Could you please help me?"),
    KonjExample("Konjunktiv II", "Ordering", "Ich hätte gern einen Tee.", "I would like a tea."),
    KonjExample("Konjunktiv II", "Unreal wish", "Wenn ich mehr Zeit hätte, würde ich reisen.", "If I had more time, I would travel."),
    KonjExample("Konjunktiv II", "Advice", "Du solltest früher schlafen gehen.", "You should go to sleep earlier."),
    KonjExample("Konjunktiv I", "News quote (sein)", "Er sagte, er sei krank.", "He said he was sick (reported)."),
    KonjExample("Konjunktiv I", "News quote (haben)", "Sie erklärte, sie habe keine Zeit.", "She stated she had no time."),
    KonjExample("Konjunktiv I", "News quote (können)", "Die Polizei teilt mit, man könne weiterfahren.", "Police report one may proceed."),
)

@Composable
fun KonjunktivStudioScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableStateOf("Konjunktiv II") }
    val filtered = remember(tab) { konjExamples.filter { it.mode == tab } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Konjunktiv I & II Studio", "Polite requests, wishes & reported news speech", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "Konjunktiv II", onClick = { tab = "Konjunktiv II" }, label = { Text(com.example.core.tr("Konjunktiv II (Polite/Wish)")) }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = tab == "Konjunktiv I", onClick = { tab = "Konjunktiv I" }, label = { Text(com.example.core.tr("Konjunktiv I (News)")) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            items(filtered, key = { it.german }) { ex ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(ex.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(ex.german, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(ex.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(ex.german) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
