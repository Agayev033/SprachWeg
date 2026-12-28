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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private val podcastSampleScripts = listOf(
    "Kaffeehaus-Kultur" to "In Deutschland und Österreich gehört der Besuch im Kaffeehaus zum Alltag. Menschen treffen sich dort zum Reden, Lesen oder Arbeiten. Neben Filterkaffee bestellen viele einen Cappuccino oder ein Stück Käsekuchen. Am Wochenende sind die Bäckereien schon früh morgens voll.",
    "Pünktlichkeit im Alltag" to "Pünktlichkeit gilt im deutschsprachigen Raum als Zeichen von Respekt. Wer zu einem Termin eingeladen ist, erscheint meist fünf Minuten früher. Bei Verspätungen durch Bus oder Bahn schreibt man kurz eine Nachricht. So wissen alle Bescheid und niemand muss unnötig warten.",
    "Paste Custom Text" to "",
)

@Composable
fun AudioPodcastModeScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    var selectedTitle by remember { mutableStateOf(podcastSampleScripts.first().first) }
    var customText by remember { mutableStateOf("") }
    var currentIdx by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var rate by remember { mutableFloatStateOf(0.95f) }

    val fullText = if (selectedTitle == "Paste Custom Text") customText else {
        podcastSampleScripts.firstOrNull { it.first == selectedTitle }?.second.orEmpty()
    }
    val sentences = remember(fullText) {
        fullText.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    LaunchedEffect(playing, currentIdx, sentences, rate) {
        if (playing && sentences.isNotEmpty()) {
            val safeIdx = currentIdx.coerceIn(0, sentences.lastIndex)
            val line = sentences[safeIdx]
            onSpeak(line, rate)
            val delayMs = ((line.length * 72L) / rate.coerceAtLeast(0.6f)).toLong().coerceIn(2200L, 7000L)
            delay(delayMs)
            if (safeIdx < sentences.lastIndex) {
                currentIdx = safeIdx + 1
            } else {
                playing = false
                onRecordMinutes(2)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Audio Podcast Mode",
            subtitle = "Turn any German text into a hands-free playlist",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(podcastSampleScripts, key = { it.first }) { pair ->
                        FilterChip(
                            selected = selectedTitle == pair.first,
                            onClick = { selectedTitle = pair.first; currentIdx = 0; playing = false },
                            label = { Text(pair.first) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            if (selectedTitle == "Paste Custom Text") {
                item {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it; currentIdx = 0 },
                        label = { Text(com.example.core.tr("Paste article or book chapter")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("podcast_custom_input"),
                    )
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Speed ${String.format("%.2fx", rate)}", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = rate,
                                onValueChange = { rate = it },
                                valueRange = 0.65f..1.40f,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { currentIdx = (currentIdx - 1).coerceAtLeast(0) },
                                enabled = sentences.isNotEmpty(),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("podcast_prev_btn"),
                            ) {
                                Icon(Icons.Filled.Replay10, contentDescription = "Previous sentence")
                            }
                            Button(
                                onClick = { if (sentences.isNotEmpty()) playing = !playing },
                                enabled = sentences.isNotEmpty(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("podcast_play_btn"),
                            ) {
                                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr(if (playing) "Pause" else "Play Playlist"))
                            }
                            OutlinedButton(
                                onClick = { if (sentences.isNotEmpty()) currentIdx = (currentIdx + 1).coerceAtMost(sentences.lastIndex) },
                                enabled = sentences.isNotEmpty(),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("podcast_next_btn"),
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = "Next sentence")
                            }
                        }
                    }
                }
            }

            itemsIndexed(sentences) { idx, line ->
                val active = idx == currentIdx
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f) else MaterialTheme.colorScheme.surface,
                    onClick = {
                        currentIdx = idx
                        onSpeak(line, rate)
                    },
                ) {
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
