package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.data.database.ExamAttemptEntity
import com.example.data.exams.ExamQuestionItem
import com.example.data.exams.SeedExamBank
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
fun ExamPrepScreen(
    attempts: List<ExamAttemptEntity>,
    questionBank: List<ExamQuestionItem> = SeedExamBank.builtInCoreQuestions,
    onBack: () -> Unit,
    onRecordAttempt: (String, CefrLevel, String, Int, Int, Int) -> Unit,
    onOpenExamDownloads: () -> Unit = {},
    onImportExamJson: (String, String) -> Unit = { _, _ -> },
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var board by remember { mutableStateOf("Goethe") }
    var level by remember { mutableStateOf(CefrLevel.A1) }
    var skill by remember { mutableStateOf("Lesen") }
    var started by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var submitted by remember { mutableStateOf(false) }

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "exam_pack.json"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                }.orEmpty()
            }.getOrDefault("")
            if (raw.isNotBlank()) onImportExamJson(raw, displayName)
        }
    }

    val boardExact = remember(questionBank, board, level, skill) {
        questionBank.filter {
            it.board.equals(board, ignoreCase = true) &&
                it.cefrLevel.equals(level.code, ignoreCase = true) &&
                it.skill.equals(skill, ignoreCase = true)
        }
    }
    val boardSkill = remember(questionBank, board, skill) {
        questionBank.filter {
            it.board.equals(board, ignoreCase = true) && it.skill.equals(skill, ignoreCase = true)
        }
    }
    val exactMatches = remember(questionBank, level, skill) {
        questionBank.filter { it.cefrLevel.equals(level.code, ignoreCase = true) && it.skill.equals(skill, ignoreCase = true) }
    }
    val questions = remember(boardExact, boardSkill, exactMatches, questionBank, skill) {
        when {
            boardExact.isNotEmpty() -> boardExact
            boardSkill.isNotEmpty() -> boardSkill
            exactMatches.isNotEmpty() -> exactMatches
            else -> questionBank.filter { it.skill.equals(skill, ignoreCase = true) }.take(6)
        }
    }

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
            subtitle = "${questionBank.size} items · Goethe · TELC · DTZ · ÖSD · TestDaF",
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

            // Download & Import Exam DB actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenExamDownloads,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("exam_download_packs_btn"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download DBs", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { jsonPicker.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("exam_import_json_btn"),
                    ) {
                        Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import JSON", maxLines = 1)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Goethe", "TELC", "DTZ", "ÖSD", "TestDaF").forEach { b ->
                        FilterChip(selected = board == b, onClick = { board = b; started = false; submitted = false; answers = emptyMap() }, label = { Text(b) })
                    }
                }
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2, CefrLevel.C1, CefrLevel.C2).forEach { lvl ->
                        FilterChip(selected = level == lvl, onClick = { level = lvl; started = false; submitted = false; answers = emptyMap() }, label = { Text(lvl.code) })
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
                            Text(
                                "${questions.size} practice items ready (${if (exactMatches.isNotEmpty()) "exact ${level.code} match" else "mixed $skill bank — install more packs for dedicated ${level.code} items"}).",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = { started = true; elapsedSec = 0; answers = emptyMap(); submitted = false },
                                enabled = questions.isNotEmpty(),
                            ) {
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CefrBadge(q.cefrLevel)
                                    Text(q.packTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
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
                                if (submitted && q.explanation.isNotBlank()) {
                                    Text(
                                        q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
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

            // Official Exam Portals & Community AnkiWeb Decks
            item { Text("Official Exam Portals & AnkiWeb Decks", style = MaterialTheme.typography.titleMedium) }
            items(SeedExamBank.officialGoetheLinks, key = { it.url }) { link ->
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CefrBadge(link.level)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(link.title, style = MaterialTheme.typography.titleSmall)
                            Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open official Goethe page", tint = MaterialTheme.colorScheme.primary)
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
