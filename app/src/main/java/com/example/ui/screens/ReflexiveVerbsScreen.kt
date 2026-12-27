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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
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
import com.example.ui.components.SubScreenHeader

private data class ReflexiveRule(
    val verb: String,
    val prepAndCase: String,
    val exampleDe: String,
    val meaningEn: String,
)

private data class ReflexiveQuiz(
    val sentence: String,
    val options: List<String>,
    val answerIndex: Int,
    val note: String,
)

private val reflexiveList = listOf(
    ReflexiveRule("sich freuen auf / über", "+ Akkusativ", "Ich freue mich sehr auf das Wochenende.", "to look forward to / be happy about"),
    ReflexiveRule("sich interessieren für", "+ Akkusativ", "Sie interessiert sich für Architektur.", "to be interested in"),
    ReflexiveRule("sich erinnern an", "+ Akkusativ", "Erinnerst du dich an unseren Urlaub?", "to remember"),
    ReflexiveRule("sich waschen (mit Objekt)", "Dativ (mir / dir / sich)", "Ich wasche mir morgens das Gesicht.", "to wash one's (body part) — Dativ when object present"),
    ReflexiveRule("sich beeilen", "Akkusativ (mich / dich)", "Wir müssen uns jetzt beeilen!", "to hurry up"),
    ReflexiveRule("sich etwas vorstellen", "Dativ (mir / dir / sich)", "Das kann ich mir kaum vorstellen.", "to imagine something"),
)

private val reflexiveQuizzes = listOf(
    ReflexiveQuiz("Ich wasche ___ jetzt die Hände.", listOf("mich", "mir", "sich", "uns"), 1, "Because 'die Hände' is already the Akkusativ object, the person takes Dativ ('mir')."),
    ReflexiveQuiz("Freust du ___ schon auf die Reise?", listOf("dir", "dich", "sich", "mich"), 1, "'sich freuen' with no second body-part/thing takes Akkusativ ('dich')."),
    ReflexiveQuiz("Ich kann ___ das gut vorstellen!", listOf("mich", "mir", "dich", "euch"), 1, "'sich etwas (Akk.) vorstellen' always uses Dativ ('mir') for the person."),
    ReflexiveQuiz("Er interessiert ___ für klassische Musik.", listOf("ihm", "ihn", "sich", "mir"), 2, "3rd person singular/plural reflexive pronoun is always 'sich'."),
)

@Composable
fun ReflexiveVerbsScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    var idx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val q = reflexiveQuizzes[idx % reflexiveQuizzes.size]

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Reflexive Verbs & sich", "Akkusativ (mich/dich) vs. Dativ (mir/dir)", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(com.example.core.trf("Quick Check ({1}/{2})", (idx % reflexiveQuizzes.size) + 1, reflexiveQuizzes.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(q.sentence, style = MaterialTheme.typography.headlineMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            q.options.forEachIndexed { i, opt ->
                                OutlinedButton(
                                    onClick = {
                                        if (i == q.answerIndex) {
                                            LearnerGamificationStore.addXp(gPrefs, 10)
                                            feedback = "Richtig! ${q.note}"
                                        } else {
                                            feedback = "Expected '${q.options[q.answerIndex]}'. ${q.note}"
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("reflexive_opt_$i"),
                                ) { Text(opt) }
                            }
                        }
                        feedback?.let {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                                Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                            }
                            Button(
                                onClick = { feedback = null; idx += 1 },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) { Text(com.example.core.tr("Next")) }
                        }
                    }
                }
            }
            items(reflexiveList, key = { it.verb }) { item ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.verb, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(item.prepAndCase, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(item.exampleDe, style = MaterialTheme.typography.bodyMedium)
                            Text(item.meaningEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(item.exampleDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
