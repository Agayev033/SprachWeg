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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PsychologyAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.core.SupportLanguage
import com.example.data.database.FlashcardEntity
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class WeakCramItem(
    val id: String,
    val sourceBadge: String,
    val prompt: String,
    val answer: String,
    val tip: String,
    val mistakeId: String? = null,
)

@Composable
fun WeakWordsCramScreen(
    flashcards: List<FlashcardEntity>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }
    val gamPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var mistakes by remember { mutableStateOf(LearnerExtrasStore.loadMistakes(extrasPrefs)) }
    var masteredIds by remember { mutableStateOf(emptySet<String>()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(gamPrefs)) }

    val queue = remember(flashcards, mistakes, masteredIds, supportLanguage) {
        val fromMistakes = mistakes
            .filter { !it.mastered }
            .map { m ->
                WeakCramItem(
                    id = "mk_${m.id}",
                    sourceBadge = m.source,
                    prompt = m.prompt,
                    answer = m.correctAnswer,
                    tip = m.tip.ifBlank { "Previously answered: ${m.wrongAnswer}" },
                    mistakeId = m.id,
                )
            }
        val fromCards = flashcards
            .filter { it.lapses > 0 || it.easeFactor < 2.3 }
            .sortedByDescending { it.lapses }
            .take(25)
            .map { c ->
                val meaning = when (supportLanguage) {
                    SupportLanguage.AZ -> c.backAz.ifBlank { c.backEn }
                    SupportLanguage.TR -> c.backTr.ifBlank { c.backEn }
                    else -> c.backEn
                }
                WeakCramItem(
                    id = "fc_${c.id}",
                    sourceBadge = "Lapsed Card (${c.lapses}×)",
                    prompt = "${c.article} ${c.frontText}".trim(),
                    answer = meaning,
                    tip = c.exampleDe.ifBlank { c.promptHint },
                )
            }
        (fromMistakes + fromCards).filter { it.id !in masteredIds }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Weak Words Cram Mode",
            subtitle = "${queue.size} tricky items queued · $totalXp XP",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (queue.isEmpty()) {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(com.example.core.tr("You're all caught up!"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            com.example.core.tr("No lapsed flashcards or unmastered mistakes right now. Try Match Madness, Audio-Only Listen, or Cloze Cards — any tricky words automatically appear here."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onBack,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("weak_cram_done_back_btn"),
                        ) { Text(com.example.core.tr("Back to Practice")) }
                    }
                }
            } else {
                val item = queue[currentIndex % queue.size]

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            item.sourceBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        "${(currentIndex % queue.size) + 1} / ${queue.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Filled.PsychologyAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            item.prompt,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        IconButton(
                            onClick = { onSpeak(item.prompt) },
                            modifier = Modifier.testTag("weak_cram_speak_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear German")
                        }
                        if (revealed) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        item.answer,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (item.tip.isNotBlank()) {
                                        Text(
                                            item.tip,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!revealed) {
                    Button(
                        onClick = {
                            revealed = true
                            onSpeak(item.prompt)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("weak_cram_reveal_btn"),
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(com.example.core.tr("Show Answer"))
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                revealed = false
                                currentIndex = (currentIndex + 1) % queue.size
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("weak_cram_again_btn"),
                        ) { Text(com.example.core.tr("Keep Drilling")) }
                        Button(
                            onClick = {
                                if (item.mistakeId != null) {
                                    val updated = mistakes.map {
                                        if (it.id == item.mistakeId) it.copy(mastered = true) else it
                                    }
                                    mistakes = updated
                                    LearnerExtrasStore.saveMistakes(extrasPrefs, updated)
                                }
                                masteredIds = masteredIds + item.id
                                totalXp = LearnerGamificationStore.awardActivityXp(gamPrefs, 10, "q_review", 1)
                                onRecordMinutes(1)
                                revealed = false
                                currentIndex = 0
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("weak_cram_got_it_btn"),
                        ) { Text(com.example.core.tr("Got it! (+10 XP)")) }
                    }
                }
            }
        }
    }
}
