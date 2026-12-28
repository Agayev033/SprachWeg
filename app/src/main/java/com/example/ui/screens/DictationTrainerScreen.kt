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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.exams.ListeningSpeakingTestBank
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private val umlautChars = listOf("ä", "ö", "ü", "ß", "Ä", "Ö", "Ü")
private val speedOptions = listOf(0.6f, 0.8f, 1.0f, 1.2f, 1.4f)

data class DictationDiffResult(
    val accuracyPercent: Int,
    val annotatedTarget: AnnotatedString,
    val umlautHint: Boolean,
)

fun computeDictationDiff(target: String, typed: String): DictationDiffResult {
    val cleanTarget = target.trim()
    val cleanTyped = typed.trim()
    var matches = 0
    var umlautMismatch = false
    val maxLen = cleanTarget.length.coerceAtLeast(1)

    val annotated = buildAnnotatedString {
        cleanTarget.forEachIndexed { idx, expected ->
            val got = cleanTyped.getOrNull(idx)
            when {
                got != null && got == expected -> {
                    matches++
                    withStyle(SpanStyle(color = Color(0xFF1B8A5A), fontWeight = FontWeight.SemiBold)) {
                        append(expected)
                    }
                }
                got != null && got.equals(expected, ignoreCase = true) -> {
                    matches++
                    withStyle(SpanStyle(color = Color(0xFFD97706), fontWeight = FontWeight.SemiBold)) {
                        append(expected)
                    }
                }
                else -> {
                    if (expected in "äöüßÄÖÜ") umlautMismatch = true
                    withStyle(
                        SpanStyle(
                            color = if (expected in "äöüßÄÖÜ") Color(0xFFD97706) else Color(0xFFDC2626),
                            fontWeight = FontWeight.Bold,
                        )
                    ) { append(expected) }
                }
            }
        }
    }
    val pct = ((matches.toFloat() / maxLen) * 100f).toInt().coerceIn(0, 100)
    return DictationDiffResult(pct, annotated, umlautMismatch)
}

@Composable
fun DictationTrainerScreen(
    initialLevel: String,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    var level by remember { mutableStateOf(initialLevel) }
    val sentences = remember(level) {
        val pack = ListeningSpeakingTestBank.forLevel(level)
        pack.listening.map { it.audioDe } + pack.speaking.map { it.targetDe }
    }
    var index by remember(level) { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(0.9f) }
    var input by remember(level, index) { mutableStateOf("") }
    var checked by remember(level, index) { mutableStateOf(false) }
    var totalChecked by remember { mutableIntStateOf(0) }
    var cumulativeScore by remember { mutableIntStateOf(0) }

    val target = sentences[index % sentences.size]
    val diff = remember(checked, target, input) {
        if (checked) computeDictationDiff(target, input) else null
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Dictation Speed Trainer",
            subtitle = if (totalChecked == 0) "Listen & type exact German (ä ö ü ß)" else "Avg accuracy: ${cumulativeScore / totalChecked}% ($totalChecked checked)",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListeningSpeakingTestBank.allLevels.forEach { lvl ->
                        FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl) })
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CefrBadge(level)
                            Text(com.example.core.trf("Sentence {1} / {2}", (index % sentences.size) + 1, sentences.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        }
                        Text(com.example.core.tr("Playback speed"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            speedOptions.forEach { spd ->
                                FilterChip(
                                    selected = speed == spd,
                                    onClick = { speed = spd },
                                    label = { Text("${spd}x") },
                                    modifier = Modifier.testTag("dictation_speed_$spd"),
                                )
                            }
                        }
                        Button(
                            onClick = { onSpeak(target, speed) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dictation_play_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(com.example.core.trf("Play Sentence at {1}x", speed))
                        }
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it; if (checked) checked = false },
                            label = { Text(com.example.core.tr("Type what you heard")) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("dictation_input"),
                        )
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            umlautChars.forEach { ch ->
                                OutlinedButton(
                                    onClick = { input += ch },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(ch, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val res = computeDictationDiff(target, input)
                                    if (!checked) {
                                        checked = true
                                        totalChecked++
                                        cumulativeScore += res.accuracyPercent
                                        if (totalChecked % 3 == 0) onRecordMinutes(2)
                                    }
                                },
                                enabled = input.isNotBlank(),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("dictation_check_btn"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(com.example.core.tr("Check"))
                            }
                            OutlinedButton(
                                onClick = { index++; checked = false; input = "" },
                                modifier = Modifier.height(48.dp).testTag("dictation_next_btn"),
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(com.example.core.tr("Next"))
                            }
                        }
                    }
                }
            }
            if (diff != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(com.example.core.trf("Accuracy: {1}%", diff.accuracyPercent), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(diff.annotatedTarget, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (diff.umlautHint) "Amber marks missing/wrong umlauts (ä/ö/ü/ß) — green matches, red differs."
                                else "Green matches, amber differs in case, red marks missing/wrong characters.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
