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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class ClozePromptCard(
    val id: String,
    val level: String,
    val maskedSentence: String,
    val fullSentence: String,
    val missingWord: String,
    val hint: String,
    val translation: String,
)

private val clozeCuratedBank = listOf(
    ClozePromptCard("cl_1", "A1", "Ich _____ jeden Morgen einen starken Kaffee.", "Ich trinke jeden Morgen einen starken Kaffee.", "trinke", "verb: to drink (ich)", "I drink a strong coffee every morning."),
    ClozePromptCard("cl_2", "A1", "Mein Bruder wohnt in _____ kleinen Wohnung.", "Mein Bruder wohnt in einer kleinen Wohnung.", "einer", "indefinite article, dative feminine", "My brother lives in a small apartment."),
    ClozePromptCard("cl_3", "A2", "Kannst du mir bitte das Fenster _____?", "Kannst du mir bitte das Fenster öffnen?", "öffnen", "infinitive verb: to open", "Can you please open the window for me?"),
    ClozePromptCard("cl_4", "A2", "Wir fahren morgen _____ dem Zug nach München.", "Wir fahren morgen mit dem Zug nach München.", "mit", "preposition + dative: by/with", "We are going to Munich by train tomorrow."),
    ClozePromptCard("cl_5", "B1", "Ich lerne Deutsch, _____ ich in Berlin studieren möchte.", "Ich lerne Deutsch, weil ich in Berlin studieren möchte.", "weil", "subordinating conjunction: because", "I learn German because I want to study in Berlin."),
    ClozePromptCard("cl_6", "B1", "Er interessiert sich sehr _____ moderne Geschichte.", "Er interessiert sich sehr für moderne Geschichte.", "für", "verb prep: sich interessieren + ___", "He is very interested in modern history."),
    ClozePromptCard("cl_7", "B2", "_____ des schlechten Wetters gehen wir wandern.", "Trotz des schlechten Wetters gehen wir wandern.", "Trotz", "preposition + genitive: despite", "Despite the bad weather, we are going hiking."),
    ClozePromptCard("cl_8", "B2", "Wenn ich mehr Zeit _____, würde ich öfter kochen.", "Wenn ich mehr Zeit hätte, würde ich öfter kochen.", "hätte", "Konjunktiv II of haben", "If I had more time, I would cook more often."),
    ClozePromptCard("cl_9", "C1", "Die Lösung hängt maßgeblich _____ der Umsetzung ab.", "Die Lösung hängt maßgeblich von der Umsetzung ab.", "von", "verb prep: abhängen + ___", "The solution depends decisively on implementation."),
    ClozePromptCard("cl_10", "C2", "Er konnte die Jury durch seine _____ Argumentation überzeugen.", "Er konnte die Jury durch seine schlüssige Argumentation überzeugen.", "schlüssige", "adjective: conclusive / coherent", "He was able to convince the jury with coherent argumentation."),
)

@Composable
fun ClozeCardsScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gamPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    val deck = remember(vocab, supportLanguage) {
        val dynamic = vocab
            .filter { it.exampleDe.isNotBlank() && it.german.length >= 3 && it.exampleDe.contains(it.german, ignoreCase = true) }
            .take(12)
            .map { v ->
                val regex = Regex(Regex.escape(v.german), RegexOption.IGNORE_CASE)
                val meaning = when (supportLanguage) {
                    SupportLanguage.AZ -> v.meaningAz.ifBlank { v.meaningEn }
                    SupportLanguage.TR -> v.meaningTr.ifBlank { v.meaningEn }
                    else -> v.meaningEn
                }
                val exMeaning = when (supportLanguage) {
                    SupportLanguage.AZ -> v.exampleAz.ifBlank { v.exampleEn }
                    SupportLanguage.TR -> v.exampleTr.ifBlank { v.exampleEn }
                    else -> v.exampleEn
                }
                ClozePromptCard(
                    id = "cl_v_${v.id}",
                    level = v.cefrLevel,
                    maskedSentence = v.exampleDe.replace(regex, "_____"),
                    fullSentence = v.exampleDe,
                    missingWord = v.german,
                    hint = "${v.wordClass}: $meaning",
                    translation = exMeaning.ifBlank { meaning },
                )
            }
        (clozeCuratedBank + dynamic).ifEmpty { clozeCuratedBank }
    }

    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var reviewedCount by remember { mutableIntStateOf(0) }
    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(gamPrefs)) }

    val card = deck[index % deck.size]

    fun gradeCard(quality: String, xp: Int) {
        if (quality == "Again") {
            LearnerExtrasStore.recordMistake(
                prefs = extrasPrefs,
                source = "Cloze Card",
                prompt = card.maskedSentence,
                wrongAnswer = "Forgot",
                correctAnswer = card.missingWord,
                tip = card.hint,
            )
        }
        reviewedCount += 1
        totalXp = LearnerGamificationStore.awardActivityXp(gamPrefs, xp, "q_review", 1)
        if (reviewedCount % 5 == 0) onRecordMinutes(2)
        revealed = false
        showHint = false
        index = (index + 1) % deck.size
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Cloze Context Cards",
            subtitle = "Reviewed: $reviewedCount · $totalXp XP",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LinearProgressIndicator(
                progress = { ((index + 1).toFloat() / deck.size.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            Text(
                com.example.core.trf("Card {1} of {2} · {3}", index + 1, deck.size, card.level),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (revealed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (revealed) card.fullSentence else card.maskedSentence,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )

                    if (showHint && !revealed) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                com.example.core.trf("Hint: {1}", card.hint),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    if (revealed) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                com.example.core.trf("Missing word: {1}", card.missingWord),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                        Text(
                            card.translation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        IconButton(
                            onClick = { onSpeak(card.fullSentence) },
                            modifier = Modifier.testTag("cloze_speak_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear full sentence")
                        }
                    }
                }
            }

            if (!revealed) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showHint = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cloze_hint_btn"),
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(com.example.core.tr("Hint"))
                    }
                    Button(
                        onClick = {
                            revealed = true
                            onSpeak(card.fullSentence)
                        },
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("cloze_reveal_btn"),
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(com.example.core.tr("Reveal Answer"))
                    }
                }
            } else {
                Text(
                    com.example.core.tr("How well did you recall the missing word?"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { gradeCard("Again", 2) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cloze_again_btn"),
                    ) { Text(com.example.core.tr("Again")) }
                    Button(
                        onClick = { gradeCard("Good", 8) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cloze_good_btn"),
                    ) { Text(com.example.core.tr("Good")) }
                    Button(
                        onClick = { gradeCard("Easy", 12) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cloze_easy_btn"),
                    ) { Text(com.example.core.tr("Easy")) }
                }
            }
        }
    }
}
