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

private data class RelativeClauseItem(
    val caseLabel: String,
    val combinedDe: String,
    val ruleNote: String,
)

private data class RelativeQuizItem(
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val why: String,
)

private val relativeExamples = listOf(
    RelativeClauseItem("Nominativ", "Das ist der Freund, der mir beim Umzug hilft.", "Subject of the relative clause -> Nominativ 'der'; verb 'hilft' moves to the end."),
    RelativeClauseItem("Akkusativ", "Der Film, den wir gestern gesehen haben, war toll.", "Direct object ('we saw whom?') -> masculine Akkusativ 'den'."),
    RelativeClauseItem("Dativ", "Die Nachbarin, der ich mein Fahrrad geliehen habe, backt Kuchen.", "Indirect object ('leihen + Dativ') -> feminine Dativ 'der'."),
    RelativeClauseItem("Dativ Plural (denen)", "Die Kolleginnen, mit denen ich arbeite, sind sehr nett.", "Plural Dativ relative pronoun is 'denen' (NOT 'den')."),
    RelativeClauseItem("Genitiv (dessen / deren)", "Der Autor, dessen Buch alle lesen, kommt aus Wien.", "'dessen' (m/n) and 'deren' (f/pl) mean 'whose'."),
)

private val relativeQuizzes = listOf(
    RelativeQuizItem("Das ist der Mann, ___ ich gestern gesehen habe.", listOf("der", "den", "dem", "dessen"), 1, "'Ich habe ihn gesehen' -> masculine Akkusativ = 'den'."),
    RelativeQuizItem("Die Freunde, mit ___ wir reisen, sprechen gut Deutsch.", listOf("den", "die", "denen", "deren"), 2, "'mit' always takes Dativ; plural Dativ relative pronoun = 'denen'."),
    RelativeQuizItem("Die Frau, ___ Auto vor dem Haus steht, wohnt oben.", listOf("die", "der", "deren", "dessen"), 2, "'whose car' belonging to a feminine noun = 'deren'."),
    RelativeQuizItem("Das Café, in ___ wir oft sitzen, macht tollen Tee.", listOf("das", "dem", "den", "dessen"), 1, "'sitzen' = static position (Wo?) -> neuter Dativ 'dem'."),
)

@Composable
fun RelativeClausesScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    var idx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val q = relativeQuizzes[idx % relativeQuizzes.size]

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Relative Clauses (Relativsätze)", "Connect thoughts smoothly with der/den/dem/dessen", onBack = onBack)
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
                        Text(com.example.core.trf("Pick the Pronoun ({1}/{2})", (idx % relativeQuizzes.size) + 1, relativeQuizzes.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(q.prompt, style = MaterialTheme.typography.headlineMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            q.options.forEachIndexed { i, opt ->
                                OutlinedButton(
                                    onClick = {
                                        if (i == q.answerIndex) {
                                            LearnerGamificationStore.addXp(gPrefs, 10)
                                            feedback = "Genau! ${q.why}"
                                        } else {
                                            feedback = "Right answer: '${q.options[q.answerIndex]}'. ${q.why}"
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("rel_opt_$i"),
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
            items(relativeExamples, key = { it.caseLabel }) { ex ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ex.caseLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(ex.combinedDe, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(ex.ruleNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(ex.combinedDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
