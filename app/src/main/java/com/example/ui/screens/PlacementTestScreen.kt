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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class PlacementItem(
    val levelIndex: Int, // 0=A0..6=C2
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
)

private val placementLevels = listOf("A0", "A1", "A2", "B1", "B2", "C1", "C2")
private val placementPool: Map<Int, List<PlacementItem>> = mapOf(
    0 to listOf(
        PlacementItem(0, "What does 'Guten Morgen' mean?", listOf("Good night", "Good morning", "Thank you", "Goodbye"), 1),
        PlacementItem(0, "Choose the right word: '___ heiße Anna.'", listOf("Ich", "Du", "Wir", "Sie"), 0),
    ),
    1 to listOf(
        PlacementItem(1, "Pick the article: '___ Buch liegt auf dem Tisch.'", listOf("der", "die", "das", "den"), 2),
        PlacementItem(1, "Choose: 'Wir ___ morgen nach Köln.'", listOf("fahre", "fährst", "fahren", "fährt"), 2),
    ),
    2 to listOf(
        PlacementItem(2, "Complete: 'Ich lerne Deutsch, ___ es mir Spaß macht.'", listOf("weil", "oder", "aber", "und"), 0),
        PlacementItem(2, "Perfekt: 'Gestern ___ wir im Park spazieren ___.'", listOf("haben … gegangen", "sind … gegangen", "sind … gegeht", "haben … gehen"), 1),
    ),
    3 to listOf(
        PlacementItem(3, "Konjunktiv II: '___ Sie das bitte noch einmal erklären?'", listOf("Können", "Könnten", "Konnten", "Kann"), 1),
        PlacementItem(3, "Connector: '___ es regnete, gingen wir wandern.'", listOf("Obwohl", "Weil", "Denn", "Und"), 0),
    ),
    4 to listOf(
        PlacementItem(4, "Passive: 'Die Brücke ___ derzeit saniert.'", listOf("wird", "hat", "sei", "würde"), 0),
        PlacementItem(4, "Nuance: 'Je mehr man liest, ___ sicherer wird der Wortschatz.'", listOf("desto", "weil", "sofern", "ob"), 0),
    ),
    5 to listOf(
        PlacementItem(5, "Academic register: 'Die These ___ einer empirischen Überprüfung.'", listOf("bedarf", "brauchen", "fragt", "geht"), 0),
        PlacementItem(5, "Idiom: 'Der Vorschlag stieß auf ___ Kritik.'", listOf("harsche", "kurze", "grüne", "runde"), 0),
    ),
    6 to listOf(
        PlacementItem(6, "Register: '___ dieser Befunde verbietet sich jede Pauschalisierung.'", listOf("Angesichts", "Trotzdem", "Sondern", "Weder"), 0),
        PlacementItem(6, "Style: 'Sein Argument zeichnet sich durch hohe ___ aus.'", listOf("Stringenz", "Schwierig", "Begehren", "Abseits"), 0),
    ),
)

@Composable
fun PlacementTestScreen(
    onBack: () -> Unit,
    onApplyLevel: (CefrLevel) -> Unit,
) {
    BackHandler { onBack() }
    val maxQuestions = 10
    var currentTier by remember { mutableIntStateOf(2) } // start at A2
    var qCount by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var usedToggle by remember { mutableIntStateOf(0) }
    val tierHistory = remember { mutableStateListOf<Int>() }
    val askedTiers = remember { mutableStateListOf<Pair<Int, Boolean>>() }
    var finished by remember { mutableStateOf(false) }

    val pool = placementPool[currentTier] ?: placementPool.getValue(2)
    val item = pool[usedToggle % pool.size]

    fun answer(optIdx: Int) {
        val isRight = optIdx == item.correctIndex
        tierHistory.add(currentTier)
        askedTiers.add(currentTier to isRight)
        if (isRight) {
            correctCount++
            currentTier = (currentTier + 1).coerceAtMost(6)
        } else {
            currentTier = (currentTier - 1).coerceAtLeast(0)
        }
        qCount++
        usedToggle++
        if (qCount >= maxQuestions) finished = true
    }

    val recommendedCode = remember(finished, tierHistory.size) {
        if (!finished || tierHistory.isEmpty()) "A1"
        else {
            val avg = tierHistory.takeLast(4).average()
            val idx = avg.toInt().coerceIn(0, 6)
            placementLevels[idx]
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Adaptive Placement Test",
            subtitle = if (finished) "Recommended level ready" else "Question ${qCount + 1} of $maxQuestions · adapts to your answers",
            onBack = onBack,
        )
        if (!finished) {
            LinearProgressIndicator(progress = { qCount.toFloat() / maxQuestions }, modifier = Modifier.fillMaxWidth())
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!finished) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(placementLevels[item.levelIndex])
                                Text(com.example.core.tr("3-Minute Quick Assessment"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(item.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            item.options.forEachIndexed { idx, opt ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    onClick = { answer(idx) },
                                    modifier = Modifier.fillMaxWidth().testTag("placement_opt_$idx"),
                                ) {
                                    Text(opt, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CefrBadge(recommendedCode)
                                Text(com.example.core.trf("Recommended: {1}", recommendedCode), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                com.example.core.trf("You answered {1} of {2} accurately while stepping dynamically across A0–C2.", correctCount, maxQuestions),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = {
                                    onApplyLevel(CefrLevel.fromCode(recommendedCode))
                                    onBack()
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("placement_apply_btn"),
                            ) { Text(com.example.core.trf("Apply {1} to my profile", recommendedCode)) }
                            OutlinedButton(
                                onClick = {
                                    currentTier = 2; qCount = 0; correctCount = 0
                                    tierHistory.clear(); askedTiers.clear(); finished = false
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) { Text(com.example.core.tr("Retake Test")) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
