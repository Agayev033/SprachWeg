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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class WeakNounRow(val nom: String, val declined: String, val note: String)
private data class WeakNounQuiz(val sentence: String, val correct: String, val wrong: String, val rule: String)

private val weakNounList = listOf(
    WeakNounRow("der Junge", "den / dem / des Jungen", "ends in -e (male person)"),
    WeakNounRow("der Kollege", "den / dem / des Kollegen", "ends in -e (male person)"),
    WeakNounRow("der Student", "den / dem / des Studenten", "-ent ending"),
    WeakNounRow("der Herr", "den / dem / des Herrn", "special: -n in singular, -en in plural"),
    WeakNounRow("der Name", "den / dem / des Namens (Gen)", "special: adds -ns in Genitive"),
    WeakNounRow("der Mensch", "den / dem / des Menschen", "common weak noun"),
)

private val weakQuizBank = listOf(
    WeakNounQuiz("Ich frage den ___.", "Kollegen", "Kollege", "Weak masculine noun takes -n in Accusative."),
    WeakNounQuiz("Das Buch gehört dem ___.", "Studenten", "Student", "-ent nouns add -en in Dative."),
    WeakNounQuiz("Ich helfe dem ___.", "Herrn", "Herr", "Singular oblique form of der Herr is Herrn."),
    WeakNounQuiz("Kennst du den ___ dort?", "Jungen", "Junge", "der Junge is an N-Deklination noun."),
)

@Composable
fun NDeklinationScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    var idx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val q = weakQuizBank[idx % weakQuizBank.size]

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("N-Deklination Lab", "Weak masculine nouns that add -n / -en", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(com.example.core.tr("PICK THE CORRECT FORM"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(q.sentence, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(q.correct, q.wrong).shuffled().forEach { opt ->
                                OutlinedButton(
                                    onClick = {
                                        if (opt == q.correct) {
                                            feedback = "Richtig! ${q.rule}"
                                            LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                            onSpeak(q.sentence.replace("___", q.correct))
                                        } else {
                                            feedback = "Correct: ${q.correct} — ${q.rule}"
                                        }
                                        idx = (idx + 1) % weakQuizBank.size
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text(opt) }
                            }
                        }
                        if (feedback != null) Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item { SectionHeading("Must-Know Weak Nouns") }
            items(weakNounList, key = { it.nom }) { w ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${w.nom}  →  ${w.declined}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(w.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
