package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

@Composable
fun MatchMadnessScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    val fallbackPairs = remember {
        listOf(
            "Haus" to "house", "Wasser" to "water", "Brot" to "bread", "Zeit" to "time",
            "Freund" to "friend", "Buch" to "book", "Zug" to "train", "Arbeit" to "work",
            "Stadt" to "city", "Schule" to "school", "Brücke" to "bridge", "Morgen" to "morning",
        )
    }
    val allPairs = remember(vocab, supportLanguage) {
        val fromVocab = vocab.map {
            val de = if (it.article.isNotBlank()) "${it.article} ${it.german}" else it.german
            val meaning = pickLocalized(supportLanguage, it.meaningEn, it.meaningAz, it.meaningTr)
            de to meaning
        }.distinctBy { it.first }.filter { it.second.isNotBlank() }
        if (fromVocab.size >= 8) fromVocab.shuffled() else fallbackPairs.shuffled()
    }

    var round by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(90) }
    var running by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var selectedDeIdx by remember { mutableIntStateOf(-1) }
    var selectedMeanIdx by remember { mutableIntStateOf(-1) }
    var wrongFlash by remember { mutableStateOf(false) }

    val currentPairs = remember(round, allPairs) {
        val start = (round * 5) % allPairs.size
        List(5) { i -> allPairs[(start + i) % allPairs.size] }
    }
    val leftOrder = remember(currentPairs) { currentPairs.indices.shuffled() }
    val rightOrder = remember(currentPairs) { currentPairs.indices.shuffled() }
    val matchedIds = remember(currentPairs) { mutableStateListOf<Int>() }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (timeLeft > 0 && running) {
            delay(1000L)
            timeLeft--
        }
        if (timeLeft == 0) {
            running = false
            LearnerGamificationStore.awardActivityXp(gPrefs, (score / 10).coerceAtLeast(10))
            onRecordMinutes(2)
        }
    }

    LaunchedEffect(wrongFlash) {
        if (wrongFlash) {
            delay(350L)
            wrongFlash = false
            selectedDeIdx = -1
            selectedMeanIdx = -1
        }
    }

    fun tryMatch() {
        if (selectedDeIdx < 0 || selectedMeanIdx < 0) return
        if (selectedDeIdx == selectedMeanIdx) {
            matchedIds.add(selectedDeIdx)
            combo++
            score += 20 + combo * 5
            onSpeak(currentPairs[selectedDeIdx].first, 1.0f)
            selectedDeIdx = -1
            selectedMeanIdx = -1
            if (matchedIds.size == currentPairs.size) {
                round++
            }
        } else {
            combo = 0
            wrongFlash = true
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Match Madness Blitz",
            subtitle = "Score: $score · Combo x$combo · ${timeLeft}s",
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (timeLeft == 0) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(com.example.core.tr("Blitz Complete!"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(com.example.core.trf("Final Score: {1} · +{2} XP earned", score, (score / 10).coerceAtLeast(10)), style = MaterialTheme.typography.bodyLarge)
                            Button(
                                onClick = { score = 0; combo = 0; round++; timeLeft = 90; running = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) { Text(com.example.core.tr("Play Again (90s)")) }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        if (!running) "Tap any matching German & meaning pair to start the 90s timer!" else "Clear pairs fast for combo bonuses!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            leftOrder.forEach { pairId ->
                                val isMatched = pairId in matchedIds
                                val isSelected = selectedDeIdx == pairId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isMatched -> Color(0xFF059669).copy(alpha = 0.18f)
                                        wrongFlash && isSelected -> MaterialTheme.colorScheme.errorContainer
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                    onClick = {
                                        if (!isMatched) {
                                            if (!running) running = true
                                            selectedDeIdx = pairId
                                            tryMatch()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("blitz_de_$pairId"),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(currentPairs[pairId].first, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2)
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rightOrder.forEach { pairId ->
                                val isMatched = pairId in matchedIds
                                val isSelected = selectedMeanIdx == pairId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isMatched -> Color(0xFF059669).copy(alpha = 0.18f)
                                        wrongFlash && isSelected -> MaterialTheme.colorScheme.errorContainer
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                    onClick = {
                                        if (!isMatched) {
                                            if (!running) running = true
                                            selectedMeanIdx = pairId
                                            tryMatch()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("blitz_mean_$pairId"),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(currentPairs[pairId].second, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
