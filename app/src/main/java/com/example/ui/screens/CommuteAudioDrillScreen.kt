package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private data class CommutePrompt(
    val topic: String,
    val promptEn: String,
    val modelDe: String,
)

private val commuteDeck = listOf(
    CommutePrompt("Café", "Say: Excuse me, I would like a coffee.", "Entschuldigung, ich hätte gern einen Kaffee."),
    CommutePrompt("Café", "Ask: Can I pay by card?", "Kann ich mit Karte zahlen?"),
    CommutePrompt("Café", "Say: Keep the change, thanks!", "Stimmt so, danke!"),
    CommutePrompt("Transit", "Ask: Where is platform four?", "Wo ist Gleis vier?"),
    CommutePrompt("Transit", "Ask: Does this train go to Munich?", "Fährt dieser Zug nach München?"),
    CommutePrompt("Transit", "Say: My train is ten minutes late.", "Mein Zug hat zehn Minuten Verspätung."),
    CommutePrompt("Work", "Say: I have an appointment at ten o'clock.", "Ich habe um zehn Uhr einen Termin."),
    CommutePrompt("Work", "Ask: Could you repeat that slowly?", "Könnten Sie das bitte langsam wiederholen?"),
    CommutePrompt("Work", "Say: I will send the email tomorrow.", "Ich schicke die E-Mail morgen."),
    CommutePrompt("Small Talk", "Ask: How are you doing today?", "Wie geht es Ihnen heute?"),
    CommutePrompt("Small Talk", "Say: I'm learning German every day.", "Ich lerne jeden Tag Deutsch."),
    CommutePrompt("Small Talk", "Say: Have a nice weekend!", "Schönes Wochenende noch!"),
)

private val commuteTopics = listOf("All", "Café", "Transit", "Work", "Small Talk")
private val commutePauses = listOf(2, 3, 5)

@Composable
fun CommuteAudioDrillScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var selectedTopic by remember { mutableStateOf("All") }
    var pauseSeconds by remember { mutableIntStateOf(3) }
    var idx by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("READY") } // READY, PAUSE, ANSWER
    var countdown by remember { mutableIntStateOf(3) }
    var completedReps by remember { mutableIntStateOf(0) }

    val activeDeck = remember(selectedTopic) {
        if (selectedTopic == "All") commuteDeck else commuteDeck.filter { it.topic == selectedTopic }
    }
    val item = activeDeck[idx % activeDeck.size]

    LaunchedEffect(running, idx, pauseSeconds, activeDeck) {
        if (!running) {
            phase = "READY"
            return@LaunchedEffect
        }
        phase = "PAUSE"
        for (sec in pauseSeconds downTo 1) {
            countdown = sec
            delay(1000)
        }
        phase = "ANSWER"
        onSpeak(item.modelDe, 0.90f)
        delay(2800)
        completedReps += 1
        LearnerGamificationStore.awardActivityXp(gPrefs, 6, "q_listen", 1)
        if (completedReps % 4 == 0) onRecordMinutes(2)
        idx = (idx + 1) % activeDeck.size
    }

    val ringColor = if (phase == "ANSWER") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweep = when (phase) {
        "PAUSE" -> (countdown.toFloat() / pauseSeconds.toFloat()).coerceIn(0f, 1f) * 360f
        "ANSWER" -> 360f
        else -> 0f
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Commute Audio Drills",
            subtitle = "Pimsleur-style · $completedReps reps completed",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(commuteTopics) { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic; idx = 0; running = false },
                        label = { Text(topic) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("commute_topic_$topic"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(com.example.core.tr("Speak pause:"), style = MaterialTheme.typography.labelLarge)
                commutePauses.forEach { sec ->
                    FilterChip(
                        selected = pauseSeconds == sec,
                        onClick = { pauseSeconds = sec },
                        label = { Text("${sec}s") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Box(modifier = Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(trackColor, 0f, 360f, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(ringColor, -90f, sweep, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                }
                Text(
                    when (phase) {
                        "PAUSE" -> "$countdown"
                        "ANSWER" -> "LISTEN"
                        else -> "GO"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ringColor,
                )
            }

            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (phase == "ANSWER") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "${item.topic} · ${(idx % activeDeck.size) + 1}/${activeDeck.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        item.promptEn,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (phase == "ANSWER") item.modelDe else "Speak your German answer aloud…",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (phase == "ANSWER") FontWeight.Bold else FontWeight.Normal,
                        color = if (phase == "ANSWER") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { running = !running },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("commute_play_pause_btn"),
                ) {
                    Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(com.example.core.tr(if (running) "Pause Loop" else "Start Hands-Free"))
                }
                OutlinedButton(
                    onClick = { idx = (idx + 1) % activeDeck.size },
                    modifier = Modifier.heightIn(min = 52.dp).testTag("commute_skip_btn"),
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next prompt")
                }
            }
        }
    }
}
