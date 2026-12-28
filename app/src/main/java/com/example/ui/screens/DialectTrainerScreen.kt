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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class RegionalWordItem(
    val id: String,
    val region: String, // "Austrian", "Swiss", "Northern / Bavarian"
    val regionalDe: String,
    val hochdeutschDe: String,
    val meaning: String,
    val exampleDe: String,
)

private val regionalWordsBank = listOf(
    RegionalWordItem("rg_1", "Austrian", "Servus!", "Hallo! / Tschüss!", "Hi! / Bye!", "Servus, wie geht's dir heute?"),
    RegionalWordItem("rg_2", "Austrian", "der Jänner", "der Januar", "January", "Im Jänner schneit es oft in Wien."),
    RegionalWordItem("rg_3", "Austrian", "das Sackerl", "die Tüte", "shopping bag", "Brauchen Sie ein Sackerl?"),
    RegionalWordItem("rg_4", "Austrian", "der Erdapfel", "die Kartoffel", "potato", "Wir machen heute Erdapfelsalat."),
    RegionalWordItem("rg_5", "Austrian", "der Paradeiser", "die Tomate", "tomato", "Frische Paradeiser vom Markt."),
    RegionalWordItem("rg_6", "Swiss", "Grüezi!", "Guten Tag!", "Hello! (formal)", "Grüezi mitenand!"),
    RegionalWordItem("rg_7", "Swiss", "das Velo", "das Fahrrad", "bicycle", "Ich fahre mit dem Velo zur Arbeit."),
    RegionalWordItem("rg_8", "Swiss", "das Zmorge", "das Frühstück", "breakfast", "Gibt es heute ein feines Zmorge?"),
    RegionalWordItem("rg_9", "Swiss", "das Trottoir", "der Bürgersteig", "sidewalk", "Bitte auf dem Trottoir gehen."),
    RegionalWordItem("rg_10", "Northern / Bavarian", "Moin!", "Guten Morgen / Tag!", "Hey / Hello (any time)", "Moin! Alles gut in Hamburg?"),
    RegionalWordItem("rg_11", "Northern / Bavarian", "die Semmel", "das Brötchen", "bread roll", "Zwei Semmeln bitte, in München!"),
    RegionalWordItem("rg_12", "Northern / Bavarian", "Pfiat di!", "Mach's gut! / Tschüss!", "Take care / Bye!", "Pfiat di, bis nächste Woche!"),
)

private val dialectRegions = listOf("All", "Austrian", "Swiss", "Northern / Bavarian")

@Composable
fun DialectTrainerScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var selectedRegion by remember { mutableStateOf("All") }
    var quizIdx by remember { mutableIntStateOf(0) }
    var quizFeedback by remember { mutableStateOf<String?>(null) }

    val filtered = remember(selectedRegion) {
        if (selectedRegion == "All") regionalWordsBank else regionalWordsBank.filter { it.region == selectedRegion }
    }
    val quizTarget = regionalWordsBank[quizIdx % regionalWordsBank.size]
    val quizOptions = remember(quizIdx) {
        val distractors = regionalWordsBank.filter { it.id != quizTarget.id }.shuffled().take(2)
        (distractors + quizTarget).shuffled()
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Dialect & Regional Trainer",
            subtitle = "Hochdeutsch vs. Austria, Switzerland & North/South",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth().testTag("dialect_quiz_card"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(com.example.core.trf("QUICK MATCH · {1}", quizTarget.region.uppercase()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            com.example.core.trf("What is the Hochdeutsch word for \"{1}\"?", quizTarget.regionalDe),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            quizOptions.forEach { opt ->
                                OutlinedButton(
                                    onClick = {
                                        if (opt.id == quizTarget.id) {
                                            quizFeedback = "Correct! ${quizTarget.regionalDe} = ${quizTarget.hochdeutschDe} (${quizTarget.meaning})"
                                            LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                        } else {
                                            quizFeedback = "Actually: ${quizTarget.regionalDe} = ${quizTarget.hochdeutschDe}"
                                        }
                                        quizIdx = (quizIdx + 1) % regionalWordsBank.size
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(opt.hochdeutschDe.substringBefore(" /"), maxLines = 1)
                                }
                            }
                        }
                        if (quizFeedback != null) {
                            Text(quizFeedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dialectRegions) { reg ->
                        FilterChip(
                            selected = selectedRegion == reg,
                            onClick = { selectedRegion = reg },
                            label = { Text(reg) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dialect_reg_$reg"),
                        )
                    }
                }
            }

            item { SectionHeading("Regional Phrasebook (${filtered.size})") }

            items(filtered, key = { it.id }) { item ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    item.region,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                "${item.regionalDe}  →  ${item.hochdeutschDe}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${item.meaning} · \"${item.exampleDe}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onSpeak(item.exampleDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear example", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
