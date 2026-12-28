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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private val shadowingLoopLines = listOf(
    "Entschuldigung, könnten Sie das bitte etwas langsamer sagen?",
    "Ich hätte gern einen Kaffee und ein Stück Käsekuchen.",
    "Fährt dieser Zug direkt nach München Hauptbahnhof?",
    "Trotz des schlechten Wetters gehen wir heute spazieren.",
    "Meiner Meinung nach ist tägliches Hören sehr effektiv.",
)

@Composable
fun ShadowingLoopScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
) {
    BackHandler(onBack = onBack)
    var idx by remember { mutableIntStateOf(0) }
    var looping by remember { mutableStateOf(false) }
    var rate by remember { mutableFloatStateOf(0.85f) }
    var gapSec by remember { mutableIntStateOf(3) }
    var reps by remember { mutableIntStateOf(0) }
    val line = shadowingLoopLines[idx % shadowingLoopLines.size]

    LaunchedEffect(looping, idx, rate, gapSec) {
        while (looping) {
            onSpeak(line, rate)
            reps += 1
            val speakMs = ((line.length * 75L) / rate.coerceAtLeast(0.6f)).toLong().coerceIn(2200L, 6000L)
            delay(speakMs + gapSec * 1000L)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Shadowing Loop (A–B)", "Repeat line-by-line · $reps loops", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(com.example.core.trf("Line {1} / {2}", idx + 1, shadowingLoopLines.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(line, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Speed ${String.format("%.2fx", rate)}", style = MaterialTheme.typography.labelLarge)
                Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.6f..1.15f, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(com.example.core.tr("Echo pause:"), style = MaterialTheme.typography.labelLarge)
                listOf(2, 3, 5).forEach { s ->
                    FilterChip(selected = gapSec == s, onClick = { gapSec = s }, label = { Text("${s}s") }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { looping = !looping },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("shadow_loop_toggle_btn"),
                ) {
                    Icon(if (looping) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(com.example.core.tr(if (looping) "Stop Loop" else "Start A–B Loop"))
                }
                OutlinedButton(
                    onClick = { idx = (idx + 1) % shadowingLoopLines.size },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next line")
                }
            }
        }
    }
}
