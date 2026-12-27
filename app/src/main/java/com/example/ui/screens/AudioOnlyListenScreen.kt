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
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

@Composable
fun AudioOnlyListenScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    val deck = remember(vocab) { vocab.shuffled().ifEmpty { emptyList() } }
    var idx by remember { mutableIntStateOf(0) }
    var picked by remember(idx) { mutableIntStateOf(-1) }
    var correct by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    if (deck.size < 4) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            SubScreenHeader(title = "Audio-Only Listen & Tap", subtitle = "Need more vocabulary", onBack = onBack)
            Text(com.example.core.tr("Add at least 4 vocabulary words first."), modifier = Modifier.padding(16.dp))
        }
        return
    }

    val target = deck[idx % deck.size]
    val spokenDe = if (target.article.isNotBlank()) "${target.article} ${target.german}" else target.german
    val targetMeaning = pickLocalized(supportLanguage, target.meaningEn, target.meaningAz, target.meaningTr)

    val options = remember(idx, deck) {
        val distractors = deck.filter { it.id != target.id }.shuffled().take(3)
            .map { pickLocalized(supportLanguage, it.meaningEn, it.meaningAz, it.meaningTr) }
        (distractors + targetMeaning).shuffled()
    }
    val correctOptIdx = options.indexOf(targetMeaning)

    LaunchedEffect(idx) {
        onSpeak(spokenDe, 0.95f)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Audio-Only Listen & Tap",
            subtitle = if (total == 0) "Text stays hidden until you answer!" else "Score: $correct / $total",
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        Text(
                            if (picked >= 0) spokenDe else "Listen carefully… (hidden)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSpeak(spokenDe, 0.95f) }, modifier = Modifier.height(48.dp).testTag("listen_only_play")) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(com.example.core.tr("Replay"))
                            }
                            OutlinedButton(onClick = { onSpeak(spokenDe, 0.65f) }, modifier = Modifier.height(48.dp)) {
                                Text(com.example.core.tr("0.65x Slow"))
                            }
                        }
                    }
                }
            }
            options.forEachIndexed { oIdx, opt ->
                item(key = "ao_${idx}_$oIdx") {
                    val bg = when {
                        picked < 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        oIdx == correctOptIdx -> MaterialTheme.colorScheme.primaryContainer
                        oIdx == picked -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        onClick = {
                            if (picked < 0) {
                                picked = oIdx
                                total++
                                if (oIdx == correctOptIdx) {
                                    correct++
                                    LearnerGamificationStore.awardActivityXp(gPrefs, 10, "q_listen", 1)
                                } else {
                                    LearnerExtrasStore.recordMistake(
                                        prefs = extrasPrefs,
                                        source = "Audio-Only Mode",
                                        prompt = spokenDe,
                                        wrongAnswer = opt,
                                        correctAnswer = targetMeaning,
                                        tip = target.ipa.ifBlank { "Replay slowly and catch the stress vowel." },
                                    )
                                }
                                if (total % 5 == 0) onRecordMinutes(2)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("listen_only_opt_$oIdx"),
                    ) {
                        Text(opt, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            if (picked >= 0) {
                item {
                    Button(onClick = { idx++ }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(com.example.core.tr("Next Audio →"))
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
