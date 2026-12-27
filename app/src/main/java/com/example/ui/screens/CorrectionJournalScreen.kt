package com.example.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.extras.CorrectionJournalEntry
import com.example.data.extras.DiffTokenKind
import com.example.data.extras.LearnerGamificationStore
import com.example.data.extras.PolyglotExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class ChatPartnerScenario(
    val id: String,
    val partner: String,
    val incomingDe: String,
    val nativeModelDe: String,
    val tip: String,
)

private val journalScenarios = listOf(
    ChatPartnerScenario(
        id = "cj_landlord",
        partner = "Landlord (Vermieter)",
        incomingDe = "Hallo! Passt Ihnen morgen um 17 Uhr für die Wohnungsbesichtigung?",
        nativeModelDe = "Guten Tag! Ja, morgen um 17 Uhr passt mir sehr gut. Vielen Dank!",
        tip = "Use formal 'Sie/Guten Tag' and the dative idiom 'passt mir sehr gut'.",
    ),
    ChatPartnerScenario(
        id = "cj_coworker",
        partner = "Coworker (Kollegin)",
        incomingDe = "Hast du kurz Zeit, das Meeting für Freitag zu verschieben?",
        nativeModelDe = "Klar, ich habe gleich Zeit. Lass uns das Meeting auf Freitagvormittag verschieben.",
        tip = "Informal 'du' with colleagues; use 'verschieben auf + Akkusativ' for new dates.",
    ),
    ChatPartnerScenario(
        id = "cj_cafe",
        partner = "Café Barista",
        incomingDe = "Was darf ich Ihnen heute bringen?",
        nativeModelDe = "Ich hätte gern einen Cappuccino und ein Stück Apfelkuchen, bitte.",
        tip = "Konjunktiv II 'ich hätte gern' is the warmest, most polite way to order.",
    ),
    ChatPartnerScenario(
        id = "cj_doctor",
        partner = "Doctor Reception",
        incomingDe = "Wann haben die Beschwerden angefangen?",
        nativeModelDe = "Die Schmerzen haben gestern Abend angefangen. Kann ich heute vorbeikommen?",
        tip = "Keep the Perfekt bracket: 'haben gestern Abend angefangen'.",
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorrectionJournalScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val polyPrefs = remember(context) { PolyglotExtrasStore.prefs(context) }
    val gamPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var activeScenario by remember { mutableStateOf(journalScenarios.first()) }
    var draftReply by remember { mutableStateOf("") }
    var journalHistory by remember { mutableStateOf(PolyglotExtrasStore.loadJournal(polyPrefs)) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) draftReply = spoken
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Correction Journal",
            subtitle = "HelloTalk-style inline red/green native edits",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(journalScenarios, key = { it.id }) { sc ->
                        FilterChip(
                            selected = activeScenario.id == sc.id,
                            onClick = { activeScenario = sc; draftReply = "" },
                            label = { Text(sc.partner) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("journal_sc_${sc.id}"),
                        )
                    }
                }
            }

            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(activeScenario.partner, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(activeScenario.incomingDe, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        IconButton(onClick = { onSpeak(activeScenario.incomingDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear message")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = draftReply,
                    onValueChange = { draftReply = it },
                    label = { Text(com.example.core.tr("Write your German reply")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("journal_reply_input"),
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE")
                            }
                            runCatching { micLauncher.launch(intent) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("journal_mic_btn"),
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Speak reply", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(com.example.core.tr("Speak"))
                    }
                    Button(
                        onClick = {
                            val clean = draftReply.trim()
                            if (clean.isNotBlank()) {
                                val entry = CorrectionJournalEntry(
                                    id = "cj_${System.currentTimeMillis()}",
                                    scenarioTitle = activeScenario.partner,
                                    incomingPrompt = activeScenario.incomingDe,
                                    learnerReply = clean,
                                    nativeSuggested = activeScenario.nativeModelDe,
                                    note = activeScenario.tip,
                                    timestampMs = System.currentTimeMillis(),
                                )
                                val next = listOf(entry) + journalHistory
                                journalHistory = next
                                PolyglotExtrasStore.saveJournal(polyPrefs, next)
                                LearnerGamificationStore.awardActivityXp(gamPrefs, 18)
                                onRecordMinutes(2)
                                draftReply = ""
                            }
                        },
                        enabled = draftReply.isNotBlank(),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("journal_submit_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(com.example.core.tr("Check & Save (+18 XP)"))
                    }
                }
            }

            if (journalHistory.isNotEmpty()) {
                item { SectionHeading("Saved Corrections (${journalHistory.size})") }
                items(journalHistory, key = { it.id }) { entry ->
                    val diffTokens = remember(entry.id) {
                        PolyglotExtrasStore.buildInlineWordDiff(entry.learnerReply, entry.nativeSuggested)
                    }
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(entry.scenarioTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = { onSpeak(entry.nativeSuggested) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear native reply", modifier = Modifier.size(18.dp))
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                diffTokens.forEach { tok ->
                                    val (bg, fg, deco) = when (tok.kind) {
                                        DiffTokenKind.MATCH -> Triple(Color.Transparent, MaterialTheme.colorScheme.onSurface, TextDecoration.None)
                                        DiffTokenKind.REMOVE -> Triple(Color(0xFFEF4444).copy(alpha = 0.20f), Color(0xFFEF4444), TextDecoration.LineThrough)
                                        DiffTokenKind.ADD -> Triple(Color(0xFF10B981).copy(alpha = 0.20f), Color(0xFF10B981), TextDecoration.None)
                                    }
                                    Surface(color = bg, shape = RoundedCornerShape(5.dp)) {
                                        Text(
                                            tok.text,
                                            color = fg,
                                            textDecoration = deco,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (tok.kind == DiffTokenKind.ADD) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Text(entry.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
