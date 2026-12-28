package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerGamificationStore
import com.example.data.extras.LingqWordState
import com.example.data.extras.PolyglotExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class LingqPassage(
    val id: String,
    val level: String,
    val title: String,
    val body: String,
)

private val lingqSamplePassages = listOf(
    LingqPassage(
        id = "lq_cafe",
        level = "A1",
        title = "Im Café am Morgen",
        body = "Am Morgen gehe ich gern in das kleine Café neben dem Bahnhof. Der Kaffee riecht wunderbar und die Brötchen sind noch warm. Ich bestelle meistens einen Cappuccino und ein Stück Kuchen. Die Kellnerin ist immer freundlich und fragt, wie mein Tag beginnt.",
    ),
    LingqPassage(
        id = "lq_berlin",
        level = "A2",
        title = "Ein Wochenende in Berlin",
        body = "Letztes Wochenende bin ich mit dem Zug nach Berlin gefahren. Am Samstag haben wir das Brandenburger Tor besucht und sind lange durch den Tiergarten spaziert. Abends haben wir in einem gemütlichen Restaurant gegessen. Die Stadt ist lebendig, laut und voller Geschichte.",
    ),
    LingqPassage(
        id = "lq_arbeit",
        level = "B1",
        title = "Homeoffice oder Büro?",
        body = "Viele Menschen arbeiten heute teilweise von zu Hause aus. Dadurch sparen sie Zeit auf dem Arbeitsweg und können ihren Alltag flexibler gestalten. Trotzdem schätzen die meisten den persönlichen Austausch mit Kollegen im Büro. Eine ausgewogene Mischung scheint für viele Betriebe die beste Lösung zu sein.",
    ),
    LingqPassage(
        id = "lq_klima",
        level = "B2",
        title = "Verkehrswende in Großstädten",
        body = "Immer mehr europäische Metropolen bauen ihre Radwege aus und stärken den öffentlichen Nahverkehr. Obwohl Autofahrer zunächst skeptisch reagieren, profitieren Innenstädte spürbar von weniger Lärm und sauberer Luft. Entscheidend bleibt, dass Züge und Busse zuverlässig, pünktlich und bezahlbar sind.",
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LingQReaderScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onAddCustomWordCard: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val polyPrefs = remember(context) { PolyglotExtrasStore.prefs(context) }
    val gamPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var wordStates by remember { mutableStateOf(PolyglotExtrasStore.loadWordStates(polyPrefs)) }
    var selectedPassage by remember { mutableStateOf(lingqSamplePassages.first()) }
    var customMode by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    var activeWord by remember { mutableStateOf<String?>(null) }

    val vocabLookup = remember(vocab) {
        vocab.associateBy { PolyglotExtrasStore.normalizeToken(it.german) }
    }

    val activeText = if (customMode && customText.isNotBlank()) customText else selectedPassage.body
    val tokens = remember(activeText) {
        activeText.split(Regex("\\s+")).filter { it.isNotBlank() }
    }

    val knownTotal = remember(wordStates) {
        wordStates.values.count { it == LingqWordState.KNOWN }
    }
    val learningTotal = remember(wordStates) {
        wordStates.values.count { it == LingqWordState.LEARNING }
    }
    val newInPassage = remember(tokens, wordStates) {
        tokens.map { PolyglotExtrasStore.normalizeToken(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .count { (wordStates[it] ?: LingqWordState.NEW) == LingqWordState.NEW }
    }

    val selectedNorm = activeWord?.let { PolyglotExtrasStore.normalizeToken(it) }.orEmpty()
    val matchedVocab = vocabLookup[selectedNorm]

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Word-Status Reader",
            subtitle = "LingQ-style · $knownTotal known · $learningTotal learning",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lingqSamplePassages, key = { it.id }) { p ->
                        FilterChip(
                            selected = !customMode && selectedPassage.id == p.id,
                            onClick = { customMode = false; selectedPassage = p; activeWord = null },
                            label = { Text("${p.level} · ${p.title.take(14)}") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("lingq_passage_${p.id}"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = customMode,
                            onClick = { customMode = true },
                            label = { Text(com.example.core.tr("Paste text")) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("lingq_custom_tab"),
                        )
                    }
                }
            }

            if (customMode) {
                item {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it },
                        label = { Text(com.example.core.tr("Paste any German article or story")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("lingq_custom_input"),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LingqStatPill("New here", "$newInPassage", Color(0xFF3B82F6), Modifier.weight(1f))
                    LingqStatPill("Learning", "$learningTotal", Color(0xFFD97706), Modifier.weight(1f))
                    LingqStatPill("Known", "$knownTotal", Color(0xFF10B981), Modifier.weight(1f))
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                com.example.core.tr(if (customMode) "Custom Passage" else selectedPassage.title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = {
                                    onSpeak(activeText)
                                    onRecordMinutes(1)
                                },
                                modifier = Modifier.testTag("lingq_speak_passage_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read passage aloud")
                            }
                        }

                        Text(
                            com.example.core.tr("Tap any word to cycle: Blue (New) → Amber (Learning) → Plain (Known)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            tokens.forEach { raw ->
                                val norm = PolyglotExtrasStore.normalizeToken(raw)
                                val state = wordStates[norm] ?: LingqWordState.NEW
                                val bg = when (state) {
                                    LingqWordState.NEW -> Color(0xFF3B82F6).copy(alpha = 0.22f)
                                    LingqWordState.LEARNING -> Color(0xFFF59E0B).copy(alpha = 0.26f)
                                    LingqWordState.KNOWN -> Color.Transparent
                                }
                                Surface(
                                    color = bg,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.clickable {
                                        activeWord = raw
                                        if (norm.isNotBlank()) {
                                            val next = state.next()
                                            val updated = wordStates.toMutableMap().apply { put(norm, next) }
                                            wordStates = updated
                                            PolyglotExtrasStore.saveWordStates(polyPrefs, updated)
                                            if (next == LingqWordState.KNOWN) {
                                                LearnerGamificationStore.awardActivityXp(gamPrefs, 2)
                                            }
                                            onSpeak(raw.trim('.', ',', '!', '?', ';', ':'))
                                        }
                                    },
                                ) {
                                    Text(
                                        raw,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (raw == activeWord) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeWord != null && selectedNorm.isNotBlank()) {
                val st = wordStates[selectedNorm] ?: LingqWordState.NEW
                item {
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth().testTag("lingq_inspector_card"),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    activeWord.orEmpty().trim('.', ',', '!', '?'),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    st.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when (st) {
                                        LingqWordState.NEW -> Color(0xFF3B82F6)
                                        LingqWordState.LEARNING -> Color(0xFFD97706)
                                        LingqWordState.KNOWN -> Color(0xFF10B981)
                                    },
                                )
                            }
                            if (matchedVocab != null) {
                                val meaning = when (supportLanguage) {
                                    SupportLanguage.AZ -> matchedVocab.meaningAz.ifBlank { matchedVocab.meaningEn }
                                    SupportLanguage.TR -> matchedVocab.meaningTr.ifBlank { matchedVocab.meaningEn }
                                    else -> matchedVocab.meaningEn
                                }
                                Text(
                                    "${matchedVocab.article} ${matchedVocab.german} — $meaning".trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            } else {
                                Text(
                                    com.example.core.tr("Tap again to cycle knowledge state or save directly to your flashcards."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(
                                    onClick = { onSpeak(activeWord.orEmpty()) },
                                    label = { Text(com.example.core.tr("Hear")) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                                Button(
                                    onClick = { onAddCustomWordCard(activeWord.orEmpty().trim('.', ',', '!', '?')) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("lingq_save_word_btn"),
                                ) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(com.example.core.tr("Save Card"))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun LingqStatPill(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
