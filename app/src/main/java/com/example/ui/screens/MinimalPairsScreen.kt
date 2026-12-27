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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class MinimalPair(val wordA: String, val meanA: String, val wordB: String, val meanB: String, val tip: String)

private val minimalPairs = listOf(
    MinimalPair("schon", "already", "schön", "beautiful", "Say 'e' with rounded lips for 'ö' in schön."),
    MinimalPair("bieten", "to offer", "bitten", "to ask/beg", "Long 'ie' (ee) vs short lax 'i' before double 'tt'."),
    MinimalPair("Staat", "state/country", "Stadt", "city", "Double 'aa' stretches the vowel; 'dt' makes it short."),
    MinimalPair("Miete", "rent", "Mitte", "middle", "Long clean 'ie' vs crisp short 'i'."),
    MinimalPair("lesen", "to read", "lösen", "to solve", "Unrounded 'e' vs rounded lip 'ö'."),
    MinimalPair("Kirche", "church", "Kirsche", "cherry", "Soft palatal 'ch' hiss vs fuller 'sch' (sh)."),
    MinimalPair("Bahn", "train/track", "Bann", "spell/ban", "Silent 'h' lengthens 'a'; double 'nn' shortens it."),
    MinimalPair("Hut", "hat", "hüten", "to guard", "Back rounded 'u' vs front rounded 'ü'."),
)

@Composable
fun MinimalPairsScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var idx by remember { mutableIntStateOf(0) }
    var mysteryIsA by remember(idx) { mutableIntStateOf((idx * 3 + 1) % 2) } // deterministic alternate
    var picked by remember(idx) { mutableIntStateOf(-1) }
    var correct by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    val pair = minimalPairs[idx % minimalPairs.size]
    val mysteryWord = if (mysteryIsA == 0) pair.wordA else pair.wordB

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Minimal-Pair Ear Trainer",
            subtitle = if (total == 0) "Spot subtle German vowel & 'ch/sch' contrasts" else "Accuracy: $correct / $total",
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(com.example.core.trf("Pair {1} / {2}", (idx % minimalPairs.size) + 1, minimalPairs.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Button(onClick = { onSpeak(mysteryWord, 0.85f) }, modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pair_play_mystery")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(com.example.core.tr("Play Mystery Word"))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0 to pair.wordA to pair.meanA, 1 to pair.wordB to pair.meanB).forEach { (idAndWord, meaning) ->
                                val (choiceId, word) = idAndWord
                                val bg = when {
                                    picked < 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    choiceId == mysteryIsA -> MaterialTheme.colorScheme.primaryContainer
                                    choiceId == picked -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    onClick = {
                                        if (picked < 0) {
                                            picked = choiceId
                                            total++
                                            if (choiceId == mysteryIsA) {
                                                correct++
                                                LearnerGamificationStore.awardActivityXp(gPrefs, 10, "q_listen", 1)
                                            }
                                            if (total % 4 == 0) onRecordMinutes(1)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(word, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text(meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onSpeak(pair.wordA, 0.8f) }, modifier = Modifier.weight(1f).height(48.dp)) { Text(com.example.core.trf("Hear '{1}'", pair.wordA)) }
                            OutlinedButton(onClick = { onSpeak(pair.wordB, 0.8f) }, modifier = Modifier.weight(1f).height(48.dp)) { Text(com.example.core.trf("Hear '{1}'", pair.wordB)) }
                        }
                        if (picked >= 0) {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(com.example.core.trf("Tip: {1}", pair.tip), modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = { idx++ }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(com.example.core.tr("Next Minimal Pair →")) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
