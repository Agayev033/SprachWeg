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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class StoryChoice(val textDe: String, val tipEn: String, val nextNodeId: String, val scoreDelta: Int)
private data class StoryNode(val id: String, val speaker: String, val lineDe: String, val translationEn: String, val choices: List<StoryChoice> = emptyList(), val endingLabel: String? = null)
private data class StoryAdventure(val id: String, val title: String, val level: String, val nodes: Map<String, StoryNode>)

private val adventures = listOf(
    StoryAdventure(
        id = "flat",
        title = "Flat Viewing (Berlin)",
        level = "A2",
        nodes = mapOf(
            "start" to StoryNode(
                "start", "Vermieterin (Landlady)",
                "Guten Tag! Schön, dass Sie pünktlich sind. Möchten Sie zuerst die Küche oder den Balkon sehen?",
                "Good day! Glad you are on time. Would you like to see the kitchen or balcony first?",
                choices = listOf(
                    StoryChoice("Sehr gerne zuerst den Balkon, bitte!", "Polite and warm opening", "balcony", 20),
                    StoryChoice("Egal, zeig mir alles.", "Too informal ('du' with stranger!)", "balcony", 5),
                ),
            ),
            "balcony" to StoryNode(
                "balcony", "Vermieterin",
                "Der Balkon zeigt nach Süden. Die Warmmiete beträgt 850 Euro inklusive Nebenkosten.",
                "The balcony faces south. Warm rent is €850 including utilities.",
                choices = listOf(
                    StoryChoice("Ist das Internet schon inklusive oder extra?", "Smart practical question in formal 'Sie'", "end_good", 25),
                    StoryChoice("Das ist gut. Ich nehme die Wohnung sofort!", "Polite enthusiasm, though asking details helps", "end_ok", 15),
                ),
            ),
            "end_good" to StoryNode("end_good", "Outcome", "Das Internet kommt extra dazu, aber Sie bekommen heute Abend den Mietvertrag!", "Internet is extra, and you get the lease tonight!", endingLabel = "Best Ending — Lease Offered!"),
            "end_ok" to StoryNode("end_ok", "Outcome", "Vielen Dank für Ihr Interesse! Ich melde mich nächste Woche bei Ihnen.", "Thanks for your interest! I'll contact you next week.", endingLabel = "Solid Ending — On Shortlist"),
        ),
    ),
    StoryAdventure(
        id = "interview",
        title = "Job Interview",
        level = "B1",
        nodes = mapOf(
            "start" to StoryNode(
                "start", "Interviewer",
                "Willkommen! Erzählen Sie mir kurz, warum Sie bei uns arbeiten möchten.",
                "Welcome! Briefly tell me why you would like to work with us.",
                choices = listOf(
                    StoryChoice("Ihr Team verbindet Kreativität mit Struktur — das passt ideal zu mir.", "Strong professional phrasing", "follow", 25),
                    StoryChoice("Ich brauche einfach einen Job.", "Too blunt for a German interview", "follow", 5),
                ),
            ),
            "follow" to StoryNode(
                "follow", "Interviewer",
                "Und wie gehen Sie mit schwierigen Fristen um?",
                "And how do you handle tight deadlines?",
                choices = listOf(
                    StoryChoice("Ich priorisiere Aufgaben klar und kommuniziere frühzeitig im Team.", "Structured, calm B1/B2 answer", "end_great", 25),
                    StoryChoice("Ich arbeite meistens erst am letzten Tag.", "Honest but risky answer", "end_retry", 5),
                ),
            ),
            "end_great" to StoryNode("end_great", "Outcome", "Sehr überzeugend! Wir laden Sie gerne zum zweiten Gespräch ein.", "Very convincing! We'd love to invite you to round two.", endingLabel = "Great Ending — Invited to Round 2!"),
            "end_retry" to StoryNode("end_retry", "Outcome", "Danke für Ihre Offenheit. Wir prüfen noch weitere Bewerbungen.", "Thanks for your honesty. We are still reviewing applications.", endingLabel = "Practice Ending — Try More Formal Tone"),
        ),
    ),
    StoryAdventure(
        id = "doctor",
        title = "Doctor Visit",
        level = "A2",
        nodes = mapOf(
            "start" to StoryNode(
                "start", "Arzt (Doctor)",
                "Guten Tag! Was führt Sie heute zu mir?",
                "Hello! What brings you in today?",
                choices = listOf(
                    StoryChoice("Ich habe seit gestern Halsschmerzen und leichtes Fieber.", "Natural way to state duration ('seit gestern')", "check", 25),
                    StoryChoice("Mein Hals ist nicht gut.", "Understandable, less precise", "check", 10),
                ),
            ),
            "check" to StoryNode(
                "check", "Arzt",
                "Ich schreibe Sie drei Tage krank. Brauchen Sie eine Bescheinigung für den Arbeitgeber?",
                "I'll sign you off sick for 3 days. Do you need a note for your employer?",
                choices = listOf(
                    StoryChoice("Ja, bitte. Vielen Dank für Ihre Hilfe!", "Clear polite closing", "end_healed", 25),
                    StoryChoice("Nein, ich ruhe mich einfach aus.", "Simple polite answer", "end_healed", 20),
                ),
            ),
            "end_healed" to StoryNode("end_healed", "Outcome", "Alles klar! Trinken Sie viel Tee und gute Besserung!", "All set! Drink plenty of tea and get well soon!", endingLabel = "Complete — Gute Besserung!"),
        ),
    ),
)

@Composable
fun BranchingStoryScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    var storyIdx by remember { mutableIntStateOf(0) }
    val story = adventures[storyIdx]
    var nodeId by remember(story.id) { mutableStateOf("start") }
    var rapport by remember(story.id) { mutableIntStateOf(0) }
    var lastTip by remember(story.id) { mutableStateOf<String?>(null) }

    val node = story.nodes[nodeId] ?: story.nodes.getValue("start")

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Branching Story Adventures",
            subtitle = "Choose your German replies · Rapport score: $rapport",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    adventures.forEachIndexed { i, adv ->
                        FilterChip(selected = storyIdx == i, onClick = { storyIdx = i }, label = { Text(com.example.core.tr(adv.title)) })
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CefrBadge(story.level)
                            Text(node.speaker, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(node.lineDe, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
                        Text(node.translationEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = { onSpeak(node.lineDe, 0.9f) }, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(com.example.core.tr("Listen"))
                        }
                        lastTip?.let {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(com.example.core.trf("Feedback: {1}", it), modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            if (node.endingLabel != null) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(node.endingLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(com.example.core.trf("Total Rapport: {1} pts", rapport), style = MaterialTheme.typography.bodyMedium)
                            Button(
                                onClick = { nodeId = "start"; rapport = 0; lastTip = null },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) { Text(com.example.core.tr("Replay Story")) }
                        }
                    }
                }
            } else {
                node.choices.forEachIndexed { idx, c ->
                    item(key = "choice_${node.id}_$idx") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                rapport += c.scoreDelta
                                lastTip = c.tipEn
                                nodeId = c.nextNodeId
                                onSpeak(c.textDe, 0.95f)
                                if (story.nodes[c.nextNodeId]?.endingLabel != null) onRecordMinutes(3)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("story_choice_$idx"),
                        ) {
                            Text(c.textDe, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
