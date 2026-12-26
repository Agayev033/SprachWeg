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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class ConnectorEntry(val pair: String, val rule: String, val exampleDe: String, val meaning: String)

private val connectorsBank = listOf(
    ConnectorEntry("trotzdem", "Adverb (V2): nevertheless", "Es regnet. Trotzdem gehe ich spazieren.", "It's raining. Nevertheless I'm going for a walk."),
    ConnectorEntry("obwohl", "Subordinating (verb end): although", "Obwohl es regnet, gehe ich spazieren.", "Although it's raining, I go for a walk."),
    ConnectorEntry("einerseits … andererseits", "Double connector: on one hand…", "Einerseits ist Berlin laut, andererseits sehr spannend.", "On one hand Berlin is loud, on the other very exciting."),
    ConnectorEntry("je … desto", "Comparative: the more… the more…", "Je öfter du übst, desto besser sprichst du.", "The more often you practice, the better you speak."),
    ConnectorEntry("nicht nur … sondern auch", "Additive: not only… but also…", "Er spricht nicht nur Deutsch, sondern auch Englisch.", "He speaks not only German but also English."),
    ConnectorEntry("indem", "Manner (verb end): by doing…", "Man lernt schnell, indem man jeden Tag liest.", "You learn fast by reading every day."),
    ConnectorEntry("statt dass / anstatt zu", "Alternative: instead of", "Er schläft, statt zu lernen.", "He sleeps instead of studying."),
)

@Composable
fun ConnectorBankScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("B1–C2 Essay Connectors", "Sentence-joining transitions & verb order rules", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(connectorsBank, key = { it.pair }) { c ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(c.pair, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(c.rule, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(c.exampleDe, style = MaterialTheme.typography.bodyMedium)
                            Text(c.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(c.exampleDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
