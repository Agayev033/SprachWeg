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

private data class PassivPair(val tense: String, val activeDe: String, val passivDe: String, val type: String)

private val passivBank = listOf(
    PassivPair("Präsens", "Man baut ein Haus.", "Ein Haus wird gebaut.", "Vorgangspassiv (werden + P.II)"),
    PassivPair("Präteritum", "Man baute ein Haus.", "Ein Haus wurde gebaut.", "Vorgangspassiv (wurde + P.II)"),
    PassivPair("Perfekt", "Man hat ein Haus gebaut.", "Ein Haus ist gebaut worden.", "Vorgangspassiv (ist + P.II + worden)"),
    PassivPair("Modal", "Man muss das Auto reparieren.", "Das Auto muss repariert werden.", "Modal + P.II + werden"),
    PassivPair("Zustand (Präs.)", "Der Tisch ist gedeckt.", "Der Tisch ist gedeckt.", "Zustandspassiv (sein + P.II — state)"),
    PassivPair("Zustand (Prät.)", "Das Fenster war geöffnet.", "Das Fenster war geöffnet.", "Zustandspassiv (war + P.II — result)"),
)

@Composable
fun PassivVoiceScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var showActive by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Passiv Voice Builder", "Vorgangspassiv vs. Zustandspassiv", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = showActive, onClick = { showActive = true }, label = { Text(com.example.core.tr("Compare Active → Passiv")) }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = !showActive, onClick = { showActive = false }, label = { Text(com.example.core.tr("Passiv Only")) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            items(passivBank, key = { it.tense }) { p ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${p.tense} · ${p.type}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (showActive) {
                                Text(com.example.core.trf("Active: {1}", p.activeDe), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(p.passivDe, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { onSpeak(p.passivDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak passive")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
