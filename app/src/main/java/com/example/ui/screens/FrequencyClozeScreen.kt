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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class FreqClozeItem(
    val band: String,
    val maskedDe: String,
    val fullDe: String,
    val answer: String,
    val translation: String,
    val choices: List<String>,
)

private val freqClozeBank = listOf(
    FreqClozeItem("Top 100", "Ich _____ aus Deutschland.", "Ich komme aus Deutschland.", "komme", "I come from Germany.", listOf("komme", "habe", "gehe", "trinke")),
    FreqClozeItem("Top 100", "Das ist _____ gutes Buch.", "Das ist ein gutes Buch.", "ein", "That is a good book.", listOf("ein", "der", "den", "mit")),
    FreqClozeItem("Top 100", "Wir _____ heute keine Zeit.", "Wir haben heute keine Zeit.", "haben", "We have no time today.", listOf("haben", "sind", "gehen", "essen")),
    FreqClozeItem("Top 100", "Er _____ morgen nach Berlin.", "Er fährt morgen nach Berlin.", "fährt", "He goes to Berlin tomorrow.", listOf("fährt", "liest", "schläft", "gibt")),
    FreqClozeItem("Top 500", "Kannst du mir bitte kurz _____?", "Kannst du mir bitte kurz helfen?", "helfen", "Can you help me briefly?", listOf("helfen", "denken", "fahren", "wohnen")),
    FreqClozeItem("Top 500", "Das Wetter ist heute besonders _____.", "Das Wetter ist heute besonders schön.", "schön", "The weather is especially nice today.", listOf("schön", "langsam", "teuer", "voll")),
    FreqClozeItem("Top 500", "Ich suche eine ruhige _____.", "Ich suche eine ruhige Wohnung.", "Wohnung", "I am looking for a quiet apartment.", listOf("Wohnung", "Gabel", "Wolke", "Tasse")),
    FreqClozeItem("Top 1000", "Sie hat sich sofort für die Stelle _____.", "Sie hat sich sofort für die Stelle beworben.", "beworben", "She applied for the job right away.", listOf("beworben", "vergessen", "gekocht", "verloren")),
    FreqClozeItem("Top 1000", "Wir müssen das Problem gemeinsam _____.", "Wir müssen das Problem gemeinsam lösen.", "lösen", "We must solve the problem together.", listOf("lösen", "werfen", "backen", "fliegen")),
    FreqClozeItem("Top 1000", "Der Termin wurde leider _____.", "Der Termin wurde leider verschoben.", "verschoben", "The appointment was unfortunately postponed.", listOf("verschoben", "gegessen", "geöffnet", "gekauft")),
    FreqClozeItem("Academic", "Diese Studie _____ eine deutliche Verbesserung.", "Diese Studie belegt eine deutliche Verbesserung.", "belegt", "This study demonstrates a clear improvement.", listOf("belegt", "spielt", "klingt", "sucht")),
    FreqClozeItem("Academic", "_____ dieser Tatsache bleibt der Plan unverändert.", "Angesichts dieser Tatsache bleibt der Plan unverändert.", "Angesichts", "In view of this fact the plan remains unchanged.", listOf("Angesichts", "Während", "Neben", "Ohne")),
)

private val freqBands = listOf("All", "Top 100", "Top 500", "Top 1000", "Academic")

@Composable
fun FrequencyClozeScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gamPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var band by remember { mutableStateOf("All") }
    var typeMode by remember { mutableStateOf(false) }
    var idx by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var streak by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(gamPrefs)) }

    val deck = remember(band) {
        if (band == "All") freqClozeBank else freqClozeBank.filter { it.band == band }
    }
    val item = deck[idx % deck.size]

    fun checkAnswer(candidate: String) {
        val ok = candidate.trim().equals(item.answer, ignoreCase = true)
        if (ok) {
            streak += 1
            val xp = 8 + (streak.coerceAtMost(5))
            totalXp = LearnerGamificationStore.awardActivityXp(gamPrefs, xp, "q_review", 1)
            feedback = "Correct! (+$xp XP) ${item.fullDe}"
            onSpeak(item.fullDe)
            if (streak % 4 == 0) onRecordMinutes(1)
        } else {
            streak = 0
            feedback = "Answer: ${item.answer} — ${item.fullDe}"
            LearnerExtrasStore.recordMistake(
                prefs = extrasPrefs,
                source = "Frequency Fill",
                prompt = item.maskedDe,
                wrongAnswer = candidate,
                correctAnswer = item.answer,
                tip = "${item.band} · ${item.translation}",
            )
        }
        typed = ""
        idx = (idx + 1) % deck.size
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Frequency Mass Fill",
            subtitle = "Clozemaster-style · Streak $streak · $totalXp XP",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(freqBands) { b ->
                    FilterChip(
                        selected = band == b,
                        onClick = { band = b; idx = 0; feedback = null },
                        label = { Text(b) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("freq_band_$b"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !typeMode,
                    onClick = { typeMode = false },
                    label = { Text(com.example.core.tr("Multiple Choice")) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("freq_mode_mc"),
                )
                FilterChip(
                    selected = typeMode,
                    onClick = { typeMode = true },
                    label = { Text(com.example.core.tr("Type Answer")) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("freq_mode_type"),
                )
            }

            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(item.band, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Text(
                        item.maskedDe,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        item.translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    IconButton(onClick = { onSpeak(item.fullDe) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear sentence")
                    }
                }
            }

            if (feedback != null) {
                Surface(
                    color = if (feedback?.startsWith("Correct") == true) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(feedback.orEmpty(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }

            if (typeMode) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = { Text(com.example.core.tr("Type missing German word")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("freq_type_input"),
                )
                Button(
                    onClick = { checkAnswer(typed) },
                    enabled = typed.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("freq_submit_btn"),
                ) { Text(com.example.core.tr("Check Answer")) }
            } else {
                val options = remember(item.maskedDe) { item.choices.shuffled() }
                options.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { opt ->
                            OutlinedButton(
                                onClick = { checkAnswer(opt) },
                                modifier = Modifier.weight(1f).heightIn(min = 54.dp).testTag("freq_opt_$opt"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(opt, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
