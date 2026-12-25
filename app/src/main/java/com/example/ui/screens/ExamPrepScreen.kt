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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.data.database.ExamAttemptEntity
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private data class ExamQuestion(val prompt: String, val options: List<String>, val correctIndex: Int)

private val sampleExamQuestions: Map<String, List<ExamQuestion>> = mapOf(
    "Lesen" to listOf(
        ExamQuestion("Schild am Bahnhof: 'Rauchen verboten.' Was bedeutet das?", listOf("Rauchen ist erlaubt", "Man darf hier nicht rauchen", "Hier gibt es Zigaretten"), 1),
        ExamQuestion("E-Mail: 'Können wir unseren Termin auf Dienstag verschieben?'", listOf("Der Termin wird abgesagt", "Ein neuer Tag wird vorgeschlagen", "Der Termin findet heute statt"), 1),
        ExamQuestion("Artikel: 'Obwohl die Digitalisierung steigt, bleibt der Dialog zentral.'", listOf("Digitalisierung ersetzt Dialoge", "Trotz Digitalisierung bleibt Austausch wichtig", "Dialoge sind veraltet"), 1),
    ),
    "Hören" to listOf(
        ExamQuestion("Ansage: 'Der ICE nach München fährt heute von Gleis 7 ab.'", listOf("Gleis 4", "Gleis 7", "Gleis 10"), 1),
        ExamQuestion("Dialog: 'Ich möchte einen Termin am Freitagvormittag.'", listOf("Abends", "Morgens/Vormittags", "Am Wochenende"), 1),
    ),
    "Schreiben" to listOf(
        ExamQuestion("Formelle Anrede in einer Bewerbungs-E-Mail:", listOf("Hey Chef!", "Sehr geehrte Damen und Herren,", "Hallo du,"), 1),
        ExamQuestion("Höflicher Schlussgruß im Geschäftsbrief:", listOf("Tschüss!", "Bis gleich", "Mit freundlichen Grüßen"), 2),
    ),
    "Sprechen" to listOf(
        ExamQuestion("Wie bittet man höflich um Wiederholung?", listOf("Was?", "Könnten Sie das bitte wiederholen?", "Sag nochmal."), 1),
        ExamQuestion("Wie leitet man seine Meinung auf B1/B2 ein?", listOf("Meiner Meinung nach ...", "Ich essen ...", "Weil gut ..."), 0),
    ),
)

@Composable
fun ExamPrepScreen(
    attempts: List<ExamAttemptEntity>,
    onBack: () -> Unit,
    onRecordAttempt: (String, CefrLevel, String, Int, Int, Int) -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var board by remember { mutableStateOf("Goethe") }
    var level by remember { mutableStateOf(CefrLevel.A1) }
    var skill by remember { mutableStateOf("Lesen") }
    var started by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var submitted by remember { mutableStateOf(false) }

    val questions = sampleExamQuestions[skill].orEmpty()

    LaunchedEffect(started, submitted) {
        if (started && !submitted) {
            while (true) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.examPrepTitle,
            subtitle = "Goethe · TELC · ÖSD simulations",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(strings.examDisclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Goethe", "TELC", "ÖSD").forEach { b ->
                        FilterChip(selected = board == b, onClick = { board = b; started = false; submitted = false }, label = { Text(b) })
                    }
                }
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2, CefrLevel.C1, CefrLevel.C2).forEach { lvl ->
                        FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl.code) })
                    }
                }
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Lesen", "Hören", "Schreiben", "Sprechen").forEach { sk ->
                        FilterChip(selected = skill == sk, onClick = { skill = sk; started = false; submitted = false; answers = emptyMap() }, label = { Text(sk) })
                    }
                }
            }

            if (!started) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("$board-Zertifikat ${level.code} · $skill", style = MaterialTheme.typography.headlineMedium)
                            Text("${questions.size} original practice items with timer and local score history.", style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { started = true; elapsedSec = 0; answers = emptyMap(); submitted = false }) {
                                Text("Start timed simulation")
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Elapsed: ${elapsedSec / 60}m ${elapsedSec % 60}s", style = MaterialTheme.typography.labelLarge)
                    }
                }
                questions.forEachIndexed { qIdx, q ->
                    item {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${qIdx + 1}. ${q.prompt}", style = MaterialTheme.typography.titleMedium)
                                q.options.forEachIndexed { oIdx, opt ->
                                    val chosen = answers[qIdx] == oIdx
                                    Surface(
                                        onClick = { if (!submitted) answers = answers + (qIdx to oIdx) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            submitted && oIdx == q.correctIndex -> MaterialTheme.colorScheme.tertiaryContainer
                                            submitted && chosen && oIdx != q.correctIndex -> MaterialTheme.colorScheme.errorContainer
                                            chosen -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(opt, modifier = Modifier.padding(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    if (!submitted) {
                        Button(
                            onClick = {
                                val score = questions.indices.count { answers[it] == questions[it].correctIndex }
                                submitted = true
                                onRecordAttempt(board, level, skill, score, questions.size, elapsedSec.coerceAtLeast(1))
                            },
                            enabled = answers.size == questions.size,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) { Text("Finish & score simulation") }
                    } else {
                        val score = questions.indices.count { answers[it] == questions[it].correctIndex }
                        EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)) {
                            Text("Result: $score / ${questions.size} (${elapsedSec}s) saved locally.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            if (attempts.isNotEmpty()) {
                item { Text("Past simulations", style = MaterialTheme.typography.titleMedium) }
                items(attempts.take(6), key = { it.id }) { a ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CefrBadge(a.cefrLevel)
                                Text("${a.board} · ${a.skill}", style = MaterialTheme.typography.titleSmall)
                            }
                            Text("${a.score}/${a.totalQuestions} (${a.durationSeconds}s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
