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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class PrepQuizItem(
    val sentence: String,
    val question: String, // "Wo? (Dativ)" or "Wohin? (Akkusativ)"
    val correct: String,
    val options: List<String>,
    val rule: String,
)

private data class FixedVerbPrep(
    val verbDe: String,
    val prepCase: String,
    val meaning: String,
    val exampleDe: String,
)

private val wechselQuizBank = listOf(
    PrepQuizItem("Das Buch liegt auf ___ Tisch.", "Static location (Wo?)", "dem", listOf("dem", "den"), "No movement → Dative masculine: der → dem."),
    PrepQuizItem("Ich lege das Buch auf ___ Tisch.", "Movement toward (Wohin?)", "den", listOf("dem", "den"), "Movement to target → Accusative masculine: der → den."),
    PrepQuizItem("Die Katze schläft unter ___ Sofa.", "Static location (Wo?)", "dem", listOf("dem", "das"), "Static 'wo?' → Dative neuter: das → dem."),
    PrepQuizItem("Der Hund läuft hinter ___ Haus.", "Movement toward (Wohin?)", "das", listOf("dem", "das"), "Direction 'wohin?' → Accusative neuter stays das."),
    PrepQuizItem("Das Bild hängt an ___ Wand.", "Static location (Wo?)", "der", listOf("der", "die"), "Static 'wo?' → Dative feminine: die → der."),
    PrepQuizItem("Ich hänge das Bild an ___ Wand.", "Movement toward (Wohin?)", "die", listOf("der", "die"), "Direction 'wohin?' → Accusative feminine stays die."),
)

private val fixedVerbPreps = listOf(
    FixedVerbPrep("warten auf", "+ Akkusativ", "to wait for", "Ich warte auf den Bus."),
    FixedVerbPrep("denken an", "+ Akkusativ", "to think of", "Ich denke oft an meine Familie."),
    FixedVerbPrep("sich freuen über", "+ Akkusativ", "to be happy about (now)", "Ich freue mich über das Geschenk."),
    FixedVerbPrep("sich freuen auf", "+ Akkusativ", "to look forward to", "Wir freuen uns auf den Urlaub."),
    FixedVerbPrep("träumen von", "+ Dativ", "to dream of", "Sie träumt von einem Haus am Meer."),
    FixedVerbPrep("angst haben vor", "+ Dativ", "to be afraid of", "Er hat Angst vor dem Hund."),
    FixedVerbPrep("sprechen mit", "+ Dativ", "to speak with", "Ich spreche mit dem Lehrer."),
    FixedVerbPrep("teilnehmen an", "+ Dativ", "to participate in", "Wir nehmen an dem Kurs teil."),
)

@Composable
fun WechselpraepositionenScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var showFixed by remember { mutableStateOf(false) }
    var idx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val q = wechselQuizBank[idx % wechselQuizBank.size]

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Prepositions & Cases",
            subtitle = "Wo (Dativ) vs. Wohin (Akkusativ) + fixed verbs",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showFixed,
                        onClick = { showFixed = false },
                        label = { Text(com.example.core.tr("Wo vs. Wohin (9 Preps)")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("prep_tab_wechsel"),
                    )
                    FilterChip(
                        selected = showFixed,
                        onClick = { showFixed = true },
                        label = { Text(com.example.core.tr("Verb + Prep Pairs")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("prep_tab_fixed"),
                    )
                }
            }

            if (!showFixed) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(com.example.core.tr("📍 WO? → DATIV"), style = MaterialTheme.typography.labelLarge, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                Text(com.example.core.tr("Location / no movement (dem, der, dem, den+n)"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Surface(
                            color = Color(0xFF3B82F6).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(com.example.core.tr("➡️ WOHIN? → AKKUSATIV"), style = MaterialTheme.typography.labelLarge, color = Color(0xFF3B82F6), fontWeight = FontWeight.Bold)
                                Text(com.example.core.tr("Motion toward target (den, die, das, die)"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(q.question, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(q.sentence, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                q.options.forEach { opt ->
                                    OutlinedButton(
                                        onClick = {
                                            val right = opt == q.correct
                                            if (right) {
                                                feedback = "Richtig! ${q.rule}"
                                                LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                                onSpeak(q.sentence.replace("___", q.correct))
                                            } else {
                                                feedback = "Answer is '${q.correct}': ${q.rule}"
                                            }
                                            idx = (idx + 1) % wechselQuizBank.size
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("prep_opt_$opt"),
                                    ) { Text(opt, style = MaterialTheme.typography.titleMedium) }
                                }
                            }
                            if (feedback != null) {
                                Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                item {
                    Text(
                        com.example.core.tr("The 9 two-way prepositions: an, auf, hinter, in, neben, über, unter, vor, zwischen."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item { SectionHeading("High-Frequency Fixed Prepositions") }
                items(fixedVerbPreps, key = { it.verbDe }) { item ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${item.verbDe} (${item.prepCase})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(item.meaning, style = MaterialTheme.typography.bodySmall)
                                Text(item.exampleDe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onSpeak(item.exampleDe) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear example", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
