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
import androidx.compose.material.icons.filled.Replay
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
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private val pomodoroPresets = listOf(15, 25, 50)
private val pomodoroGoals = listOf("Grammar", "Reading", "Flashcards", "Exam Prep", "Speaking")

@Composable
fun PomodoroTimerScreen(
    onBack: () -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var isBreak by remember { mutableStateOf(false) }
    var selectedGoal by remember { mutableStateOf(pomodoroGoals.first()) }
    var remainingSec by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var completedSessions by remember { mutableIntStateOf(0) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val totalSec = if (isBreak) 5 * 60 else selectedMinutes * 60

    LaunchedEffect(running, remainingSec) {
        if (running && remainingSec > 0) {
            delay(1000)
            remainingSec -= 1
            if (remainingSec == 0) {
                running = false
                if (!isBreak) {
                    completedSessions += 1
                    onRecordMinutes(selectedMinutes)
                    val xp = (selectedMinutes * 2).coerceAtLeast(20)
                    LearnerGamificationStore.awardActivityXp(gPrefs, xp)
                    statusNote = "Session complete! Logged $selectedMinutes min & +$xp XP. Time for a 5-min break."
                    isBreak = true
                    remainingSec = 5 * 60
                } else {
                    statusNote = "Break done — ready for your next $selectedGoal block!"
                    isBreak = false
                    remainingSec = selectedMinutes * 60
                }
            }
        }
    }

    val ringColor = if (isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mins = remainingSec / 60
    val secs = remainingSec % 60

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Focus / Pomodoro Timer",
            subtitle = "Auto-logs study minutes & XP · $completedSessions done",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pomodoroPresets.forEach { m ->
                    FilterChip(
                        selected = !isBreak && selectedMinutes == m,
                        onClick = {
                            isBreak = false
                            selectedMinutes = m
                            remainingSec = m * 60
                            running = false
                        },
                        label = { Text(com.example.core.trf("{1}m Focus", m)) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pomo_preset_$m"),
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pomodoroGoals) { g ->
                    FilterChip(
                        selected = selectedGoal == g,
                        onClick = { selectedGoal = g },
                        label = { Text(g) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(trackColor, 0f, 360f, false, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(
                        ringColor,
                        -90f,
                        360f * (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f),
                        false,
                        style = Stroke(14.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (isBreak) "BREAK" else selectedGoal.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = ringColor,
                    )
                    Text(
                        String.format("%02d:%02d", mins, secs),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (statusNote != null) {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                ) {
                    Text(statusNote.orEmpty(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { running = !running },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("pomo_start_pause_btn"),
                ) {
                    Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(com.example.core.tr(if (running) "Pause" else "Start Timer"))
                }
                OutlinedButton(
                    onClick = {
                        running = false
                        remainingSec = totalSec
                    },
                    modifier = Modifier.heightIn(min = 52.dp).testTag("pomo_reset_btn"),
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = "Reset timer")
                }
            }
        }
    }
}
