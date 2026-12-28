package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class WordOrderPuzzle(
    val rule: String,
    val englishHint: String,
    val words: List<String>,
    val explanation: String,
)

private val sentenceRules = listOf("All", "V2 Rule", "weil / dass", "Separable", "TeKaMoLo")

private val puzzleBank = listOf(
    WordOrderPuzzle("V2 Rule", "Tomorrow I am going to Berlin.", listOf("Morgen", "fahre", "ich", "nach", "Berlin."), "With 'Morgen' in position 1, the conjugated verb 'fahre' MUST stay in position 2."),
    WordOrderPuzzle("V2 Rule", "Today we are reading a good book.", listOf("Heute", "lesen", "wir", "ein", "gutes", "Buch."), "Inversion keeps the verb in position 2 after time adverbs."),
    WordOrderPuzzle("weil / dass", "I stay home because it is raining.", listOf("Ich", "bleibe", "zuhause,", "weil", "es", "regnet."), "Subordinating conjunction 'weil' sends the verb 'regnet' to the very end."),
    WordOrderPuzzle("weil / dass", "She knows that German is interesting.", listOf("Sie", "weiß,", "dass", "Deutsch", "interessant", "ist."), "'dass' kicks the conjugated verb 'ist' to the end of the clause."),
    WordOrderPuzzle("Separable", "The train departs at eight o'clock.", listOf("Der", "Zug", "fährt", "um", "acht", "Uhr", "ab."), "Separable prefix 'ab' moves to the very end of a main clause."),
    WordOrderPuzzle("Separable", "I wake up early every morning.", listOf("Ich", "stehe", "jeden", "Morgen", "früh", "auf."), "'aufstehen' splits: 'stehe' in position 2, 'auf' last."),
    WordOrderPuzzle("TeKaMoLo", "I am flying to Munich today because of work.", listOf("Ich", "fliege", "heute", "wegen", "der", "Arbeit", "nach", "München."), "TeKaMoLo order: Temporal (heute) → Kausal (wegen der Arbeit) → Lokal (nach München)."),
    WordOrderPuzzle("TeKaMoLo", "He gladly walks in the park in the evening.", listOf("Er", "spaziert", "abends", "gern", "im", "Park."), "Order: Temporal (abends) → Modal (gern) → Lokal (im Park)."),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceBuilderScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var ruleFilter by remember { mutableStateOf("All") }
    val puzzles = remember(ruleFilter) {
        if (ruleFilter == "All") puzzleBank else puzzleBank.filter { it.rule == ruleFilter }
    }
    var idx by remember(ruleFilter) { mutableIntStateOf(0) }
    val puzzle = puzzles[idx % puzzles.size]

    val bank = remember(puzzle) { puzzle.words.shuffled() }
    val chosen = remember(puzzle) { mutableStateListOf<Pair<Int, String>>() }
    var checkedResult by remember(puzzle) { mutableStateOf<Boolean?>(null) }
    var showHint by remember(puzzle) { mutableStateOf(false) }
    var solvedCount by remember { mutableIntStateOf(0) }

    val builtSentence = chosen.joinToString(" ") { it.second }
    val expectedSentence = puzzle.words.joinToString(" ")

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Word-Order Sentence Builder",
            subtitle = "V2 · weil/dass · Separable · TeKaMoLo ($solvedCount solved)",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sentenceRules.forEach { r ->
                        FilterChip(selected = ruleFilter == r, onClick = { ruleFilter = r }, label = { Text(r) })
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${puzzle.rule} · ${(idx % puzzles.size) + 1}/${puzzles.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(puzzle.englishHint, style = MaterialTheme.typography.titleMedium)

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FlowRow(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (chosen.isEmpty()) {
                                    Text(com.example.core.tr("Tap word tiles below in German order…"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    chosen.forEachIndexed { pos, pair ->
                                        AssistChip(
                                            onClick = { chosen.removeAt(pos); checkedResult = null },
                                            label = { Text(pair.second) },
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            bank.forEachIndexed { bIdx, word ->
                                val used = chosen.any { it.first == bIdx }
                                if (!used) {
                                    OutlinedButton(
                                        onClick = { chosen.add(bIdx to word); checkedResult = null },
                                        modifier = Modifier.height(48.dp),
                                    ) { Text(word) }
                                }
                            }
                        }

                        if (showHint) {
                            Text(com.example.core.trf("Hint: Starts with '{1} {2}'", puzzle.words.first(), puzzle.words.getOrNull(1).orEmpty()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onSpeak(expectedSentence, 0.9f) }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(onClick = { showHint = true }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(onClick = { if (chosen.isNotEmpty()) chosen.removeAt(chosen.lastIndex); checkedResult = null }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Backspace, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = {
                                    val ok = builtSentence.equals(expectedSentence, ignoreCase = true)
                                    checkedResult = ok
                                    if (ok) {
                                        solvedCount++
                                        onSpeak(expectedSentence, 0.95f)
                                        if (solvedCount % 3 == 0) onRecordMinutes(2)
                                    } else {
                                        LearnerExtrasStore.recordMistake(
                                            prefs = extrasPrefs,
                                            source = "Sentence Builder",
                                            prompt = puzzle.englishHint,
                                            wrongAnswer = builtSentence,
                                            correctAnswer = expectedSentence,
                                            tip = puzzle.explanation,
                                        )
                                    }
                                },
                                enabled = chosen.size == puzzle.words.size,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("sentence_check_btn"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(com.example.core.tr("Check"))
                            }
                        }

                        checkedResult?.let { ok ->
                            Surface(
                                color = if (ok) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(if (ok) "✓ Perfekt! $expectedSentence" else "✗ Expected: $expectedSentence", style = MaterialTheme.typography.titleSmall)
                                    Text(puzzle.explanation, style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = { idx++ }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(com.example.core.tr("Next Sentence →")) }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
