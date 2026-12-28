package com.example.ui.screens

import com.example.core.tr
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
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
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
import java.util.Locale

private fun timedMockDurationSeconds(skill: String): Int = when (skill.lowercase(Locale.ROOT)) {
    "lesen" -> 20 * 60
    "hören", "horen" -> 15 * 60
    "schreiben" -> 20 * 60
    "sprechen" -> 15 * 60
    else -> 15 * 60
}

private fun formatMmSs(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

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
    var timedMockMode by remember { mutableStateOf(true) }
    var started by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var submitted by remember { mutableStateOf(false) }
    var autoSubmitted by remember { mutableStateOf(false) }
    var replayQuestions by remember { mutableStateOf<List<ExamQuestionItem>?>(null) }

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
    val baseQuestions = remember(boardExact, boardSkill, exactMatches, questionBank, skill) {
        when {
            boardExact.isNotEmpty() -> boardExact
            boardSkill.isNotEmpty() -> boardSkill
            exactMatches.isNotEmpty() -> exactMatches
            else -> questionBank.filter { it.skill.equals(skill, ignoreCase = true) }.take(6)
        }
    }
    val questions = replayQuestions ?: baseQuestions
    val totalAllowedSec = remember(skill) { timedMockDurationSeconds(skill) }
    val remainingSec = (totalAllowedSec - elapsedSec).coerceAtLeast(0)

    fun resetSession(keepReplay: Boolean = false) {
        started = false
        submitted = false
        autoSubmitted = false
        elapsedSec = 0
        answers = emptyMap()
        if (!keepReplay) replayQuestions = null
    }

    fun submitCurrent(wasAuto: Boolean) {
        if (submitted || questions.isEmpty()) return
        val score = questions.indices.count { answers[it] == questions[it].correctIndex }
        submitted = true
        autoSubmitted = wasAuto
        if (replayQuestions == null) {
            onRecordAttempt(board, level, skill, score, questions.size, elapsedSec.coerceAtLeast(1))
        }
    }

    LaunchedEffect(started, submitted, timedMockMode, totalAllowedSec) {
        if (started && !submitted) {
            while (!submitted) {
                delay(1000L)
                elapsedSec++
                if (timedMockMode && elapsedSec >= totalAllowedSec) {
                    submitCurrent(wasAuto = true)
                    break
                }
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
    val openOfficial = LocalOpenOfficial.current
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
                        Text(tr("Download DBs"), maxLines = 1)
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
                        Text(tr("Import JSON"), maxLines = 1)
                    }
                }
            }

            // Practice vs Timed Mock mode selector
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = timedMockMode,
                        onClick = { timedMockMode = true; resetSession() },
                        leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(com.example.core.trf("Timed Mock ({1}m)", totalAllowedSec / 60)) },
                        modifier = Modifier.testTag("exam_mode_timed_chip"),
                    )
                    FilterChip(
                        selected = !timedMockMode,
                        onClick = { timedMockMode = false; resetSession() },
                        label = { Text(tr("Untimed Practice")) },
                        modifier = Modifier.testTag("exam_mode_practice_chip"),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Goethe", "TELC", "DTZ", "ÖSD", "TestDaF").forEach { b ->
                        FilterChip(selected = board == b, onClick = { board = b; resetSession() }, label = { Text(b) })
                    }
                }
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2, CefrLevel.C1, CefrLevel.C2).forEach { lvl ->
                        FilterChip(selected = level == lvl, onClick = { level = lvl; resetSession() }, label = { Text(lvl.code) })
                    }
                }
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Lesen", "Hören", "Schreiben", "Sprechen").forEach { sk ->
                        FilterChip(selected = skill == sk, onClick = { skill = sk; resetSession() }, label = { Text(sk) })
                    }
                }
            }

            if (!started) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(com.example.core.trf("{1}-Zertifikat {2} · {3}", board, level.code, skill), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "${baseQuestions.size} items ready (${if (exactMatches.isNotEmpty()) "exact ${level.code} match" else "mixed $skill bank"})." +
                                    if (timedMockMode) " Auto-submits when ${totalAllowedSec / 60}:00 countdown reaches 00:00." else " Relaxed practice without time limit.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = {
                                    replayQuestions = null
                                    started = true
                                    elapsedSec = 0
                                    answers = emptyMap()
                                    submitted = false
                                    autoSubmitted = false
                                },
                                enabled = baseQuestions.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exam_start_btn"),
                            ) {
                                Text(if (timedMockMode) "Start timed mock (${totalAllowedSec / 60}:00)" else "Start practice session")
                            }
                        }
                    }
                }
            } else {
                item {
                    val isUrgent = timedMockMode && remainingSec <= 120 && !submitted
                    val answeredRatio = if (questions.isEmpty()) 0f else answers.size.toFloat() / questions.size
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (isUrgent) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        Icons.Filled.Timer,
                                        contentDescription = null,
                                        tint = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = if (timedMockMode) "Remaining: ${formatMmSs(remainingSec)}" else "Elapsed: ${formatMmSs(elapsedSec)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = if (replayQuestions != null) "Mistake Replay · ${answers.size}/${questions.size}" else "${answers.size}/${questions.size} answered",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { answeredRatio },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            )
                        }
                    }
                }
                questions.forEachIndexed { qIdx, q ->
                    item(key = "exam_q_${replayQuestions != null}_${qIdx}_${q.prompt.hashCode()}") {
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
                            onClick = { submitCurrent(wasAuto = false) },
                            enabled = answers.isNotEmpty() && (answers.size == questions.size || timedMockMode),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("exam_submit_btn"),
                        ) {
                            Text(if (answers.size == questions.size) "Finish & score simulation" else "Submit early (${answers.size}/${questions.size})")
                        }
                    } else {
                        val score = questions.indices.count { answers[it] == questions[it].correctIndex }
                        val pct = if (questions.isEmpty()) 0 else (score * 100) / questions.size
                        val missed = questions.filterIndexed { idx, q -> answers[idx] != q.correctIndex }
                        val weakByLevel = missed.groupingBy { it.cefrLevel }.eachCount()
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (autoSubmitted) "Time's up — auto-submitted!" else if (replayQuestions != null) "Mistake replay complete" else "Simulation complete",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    com.example.core.trf("Score: {1} / {2} ({3}%) · {4}", score, questions.size, pct, formatMmSs(elapsedSec)),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (weakByLevel.isNotEmpty()) {
                                    Text(
                                        "Focus areas: " + weakByLevel.entries.joinToString(" · ") { "${it.key} (${it.value} missed)" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (missed.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                replayQuestions = missed
                                                started = true
                                                submitted = false
                                                autoSubmitted = false
                                                elapsedSec = 0
                                                answers = emptyMap()
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("exam_retry_missed_btn"),
                                        ) {
                                            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(com.example.core.trf("Retry {1} missed", missed.size), maxLines = 1)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { resetSession() },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Text(tr("New session"))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Official Exam Portals & Community AnkiWeb Decks
            item { Text(tr("Official Exam Portals & AnkiWeb Decks"), style = MaterialTheme.typography.titleMedium) }
            items(SeedExamBank.officialGoetheLinks, key = { it.url }) { link ->
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        runCatching {
                            if (isOfficial(link.url)) openOfficial(link.url)
                            else com.example.ui.WebActivity.open(context, link.url)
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
                            Text(com.example.core.tr(link.title), style = MaterialTheme.typography.titleSmall)
                            Text(com.example.core.tr(link.subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open official Goethe page", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (attempts.isNotEmpty()) {
                item { Text(tr("Past simulations"), style = MaterialTheme.typography.titleMedium) }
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
