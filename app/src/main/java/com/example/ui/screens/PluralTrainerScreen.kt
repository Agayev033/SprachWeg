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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class PluralRuleRow(val pattern: String, val clue: String, val example: String)
private data class PluralQuizItem(val singular: String, val plural: String, val options: List<String>, val note: String)

private val pluralRuleRows = listOf(
    PluralRuleRow("-e / ¨-e", "Most masculine & neuter 1-syllable nouns", "der Tisch → die Tische · der Ball → die Bälle"),
    PluralRuleRow("-en / -n", "90% of feminine nouns (-ung, -heit, -keit, -e)", "die Lampe → die Lampen · die Zeitung → die Zeitungen"),
    PluralRuleRow("-er / ¨-er", "Many neuter nouns", "das Kind → die Kinder · das Buch → die Bücher"),
    PluralRuleRow("-s", "Loanwords & vowel endings", "das Auto → die Autos · das Café → die Cafés"),
    PluralRuleRow("— / ¨", "Nouns ending in -er, -el, -en, -chen, -lein", "der Lehrer → die Lehrer · der Apfel → die Äpfel"),
)

private val pluralQuizBank = listOf(
    PluralQuizItem("das Buch", "die Bücher", listOf("die Bücher", "die Buche", "die Buchen", "die Buchs"), "Neuter 1-syllable → umlaut + -er."),
    PluralQuizItem("die Wohnung", "die Wohnungen", listOf("die Wohnungs", "die Wohnungen", "die Wohnunge", "die Wohnünger"), "-ung nouns always take -en."),
    PluralQuizItem("der Apfel", "die Äpfel", listOf("die Apfele", "die Apfeln", "die Äpfel", "die Apfels"), "-el masculine often adds only umlaut."),
    PluralQuizItem("das Auto", "die Autos", listOf("die Auton", "die Auter", "die Autos", "die Autoen"), "Vowel-ending loanwords take -s."),
    PluralQuizItem("der Tisch", "die Tische", listOf("die Tische", "die Tischen", "die Tischer", "die Tischs"), "Common masculine 1-syllable → -e."),
)

@Composable
fun PluralTrainerScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    var idx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val q = pluralQuizBank[idx % pluralQuizBank.size]

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Plural Rule Trainer", "5 core German plural patterns & quiz", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(com.example.core.tr("QUIZ"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(com.example.core.trf("Plural of \"{1}\"?", q.singular), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        q.options.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { opt ->
                                    OutlinedButton(
                                        onClick = {
                                            if (opt == q.plural) {
                                                feedback = "Richtig! ${q.note}"
                                                LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                                onSpeak(q.plural)
                                            } else {
                                                feedback = "Answer: ${q.plural} — ${q.note}"
                                            }
                                            idx = (idx + 1) % pluralQuizBank.size
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("plural_opt_$opt"),
                                    ) { Text(opt, maxLines = 1) }
                                }
                            }
                        }
                        if (feedback != null) Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item { SectionHeading("The 5 Patterns") }
            items(pluralRuleRows, key = { it.pattern }) { r ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), shape = RoundedCornerShape(6.dp)) {
                            Text(r.pattern, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                        Text(r.clue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(r.example, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
