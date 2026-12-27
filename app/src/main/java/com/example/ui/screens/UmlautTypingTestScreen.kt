package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private val umlautSprintSentences = listOf(
    "Die Straße in München ist sehr schön.",
    "Über die Brücke fahren Züge pünktlich.",
    "Ich hätte gern Brötchen mit Käse, bitte.",
    "Äpfel, Öl und Gemüse stehen in der Küche.",
    "Er öffnet die Tür und grüßt freundlich.",
    "Fünf Schüler üben größere Sätze laut.",
    "Die Wohnung kostet zwölfhundert Euro.",
    "Später möchte ich nach Österreich reisen.",
)

private val umlautKeyButtons = listOf("ä", "ö", "ü", "ß", "Ä", "Ö", "Ü")

@Composable
fun UmlautTypingTestScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var running by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(60) }
    var idx by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var completedChars by remember { mutableIntStateOf(0) }
    var completedCount by remember { mutableIntStateOf(0) }
    var exactCaseMatches by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var xpAwarded by remember { mutableStateOf(false) }

    val target = umlautSprintSentences[idx % umlautSprintSentences.size]

    LaunchedEffect(running, remainingSec) {
        if (running && remainingSec > 0) {
            delay(1000)
            remainingSec -= 1
            if (remainingSec == 0) {
                running = false
                finished = true
            }
        }
    }

    val elapsedMin = ((60 - remainingSec).coerceAtLeast(1)) / 60f
    val totalTyped = completedChars + input.length
    val wpm = ((totalTyped / 5f) / elapsedMin).toInt().coerceAtLeast(0)
    val accuracyPct = if (completedCount == 0) 100 else (exactCaseMatches * 100) / completedCount

    if (finished && !xpAwarded) {
        xpAwarded = true
        LearnerGamificationStore.awardActivityXp(gPrefs, (wpm / 2).coerceIn(10, 45))
        onRecordMinutes(1)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Umlaut Typing Sprint",
            subtitle = "60s ä/ö/ü/ß & noun capitalization speed test",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TypingMetricPill("Time", "${remainingSec}s", Modifier.weight(1f))
                TypingMetricPill("WPM", "$wpm", Modifier.weight(1f))
                TypingMetricPill("Exact %", "$accuracyPct%", Modifier.weight(1f))
            }

            if (finished) {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text(com.example.core.tr("Sprint Finished!"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            com.example.core.trf("{1} WPM · {2} sentences · {3}% exact capitalization & umlauts", wpm, completedCount, accuracyPct),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = {
                                remainingSec = 60
                                running = false
                                finished = false
                                xpAwarded = false
                                input = ""
                                completedChars = 0
                                completedCount = 0
                                exactCaseMatches = 0
                                idx = 0
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("typing_restart_btn"),
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(com.example.core.tr("Try Again"))
                        }
                    }
                }
            } else {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            target,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onSpeak(target) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear target sentence")
                        }
                    }
                }

                // Quick Umlaut & Eszett bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    umlautKeyButtons.forEach { key ->
                        OutlinedButton(
                            onClick = {
                                if (!running) running = true
                                input += key
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("umlaut_key_$key"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(key, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        if (!running && it.isNotEmpty()) running = true
                        input = it
                    },
                    label = { Text(com.example.core.tr("Type exact German sentence above")) },
                    modifier = Modifier.fillMaxWidth().testTag("typing_sprint_input"),
                    minLines = 2,
                )

                Button(
                    onClick = {
                        if (!running) running = true
                        completedCount += 1
                        completedChars += target.length
                        if (input.trim() == target) exactCaseMatches += 1
                        input = ""
                        idx = (idx + 1) % umlautSprintSentences.size
                    },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("typing_next_btn"),
                ) {
                    Text(com.example.core.tr("Submit Line & Next"))
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TypingMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
