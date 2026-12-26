package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class CitizenshipQuestion(
    val category: String,
    val promptDe: String,
    val options: List<String>,
    val correctIndex: Int,
    val note: String,
)

private val citizenshipBank = listOf(
    CitizenshipQuestion("Politics", "Wie heißt das Parlament in Deutschland?", listOf("Bundestag", "Senat", "Staatsrat", "Landgericht"), 0, "The Deutscher Bundestag in Berlin is the federal parliament."),
    CitizenshipQuestion("Politics", "Wie viele Bundesländer hat Deutschland?", listOf("12", "14", "16", "18"), 2, "Germany is a federal republic composed of 16 Bundesländer."),
    CitizenshipQuestion("Politics", "Welche Farben hat die deutsche Flagge?", listOf("Rot-Weiß-Blau", "Schwarz-Rot-Gold", "Grün-Weiß-Rot", "Schwarz-Gelb-Rot"), 1, "Black, red, and gold are the national colors of Germany."),
    CitizenshipQuestion("History", "Wann fiel die Berliner Mauer?", listOf("1985", "1989", "1991", "1995"), 1, "The Berlin Wall fell on November 9, 1989."),
    CitizenshipQuestion("History", "Wann ist der Tag der Deutschen Einheit?", listOf("1. Mai", "3. Oktober", "9. November", "24. Dezember"), 1, "German Unity Day is celebrated annually on October 3."),
    CitizenshipQuestion("Rights", "Was steht im Artikel 1 des Grundgesetzes?", listOf("Die Würde des Menschen ist unantastbar.", "Alle Steuern sind freiwillig.", "Es gibt keine Schulpflicht.", "Nur Männer dürfen wählen."), 0, "Human dignity is inviolable — the foundational principle of the Basic Law."),
    CitizenshipQuestion("Society", "Ab welchem Alter darf man bei der Bundestagswahl wählen?", listOf("16 Jahre", "18 Jahre", "21 Jahre", "25 Jahre"), 1, "German citizens may vote in federal elections starting at age 18."),
    CitizenshipQuestion("Society", "Wer wählt in Deutschland den Bundeskanzler / die Bundeskanzlerin?", listOf("Die Bürgermeister", "Der Bundestag", "Die Gerichte", "Die Kirchen"), 1, "The Bundestag elects the Chancellor."),
)

private val citizenCats = listOf("All", "Politics", "History", "Rights", "Society")

@Composable
fun CitizenshipTestScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var cat by remember { mutableStateOf("All") }
    var idx by remember { mutableIntStateOf(0) }
    var right by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val deck = remember(cat) {
        if (cat == "All") citizenshipBank else citizenshipBank.filter { it.category == cat }
    }
    val q = deck[idx % deck.size]
    val passPace = if (total == 0) 0 else (right * 100) / total

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Leben in Deutschland",
            subtitle = "Einbürgerungstest · $right/$total ($passPace% · pass ≥52%)",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LinearProgressIndicator(
                progress = { (passPace / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(citizenCats) { c ->
                    FilterChip(
                        selected = cat == c,
                        onClick = { cat = c; idx = 0; feedback = null },
                        label = { Text(c) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(q.category.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(q.promptDe, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    q.options.forEachIndexed { oIdx, opt ->
                        OutlinedButton(
                            onClick = {
                                total += 1
                                if (oIdx == q.correctIndex) {
                                    right += 1
                                    feedback = "Richtig! ${q.note}"
                                    LearnerGamificationStore.awardActivityXp(gPrefs, 10)
                                    onSpeak(q.options[q.correctIndex])
                                } else {
                                    feedback = "Correct: ${q.options[q.correctIndex]} — ${q.note}"
                                }
                                idx = (idx + 1) % deck.size
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("citizen_opt_$oIdx"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(opt, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (feedback != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
