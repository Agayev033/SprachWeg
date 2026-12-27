package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class LiteralTokenPair(
    val german: String,
    val literal: String,
    val roleColorHex: Long, // 0=neutral, blue=verb, amber=prefix/time, green=object
)

private data class LiteralSentenceItem(
    val id: String,
    val level: String,
    val patternTag: String,
    val fullDe: String,
    val naturalEn: String,
    val tokens: List<LiteralTokenPair>,
    val note: String,
)

private val literalSentences = listOf(
    LiteralSentenceItem(
        id = "lit_1",
        level = "A1",
        patternTag = "Separable Verb Bracket",
        fullDe = "Ich rufe dich morgen an.",
        naturalEn = "I'll call you tomorrow.",
        tokens = listOf(
            LiteralTokenPair("Ich", "I", 0xFF64748B),
            LiteralTokenPair("rufe", "call", 0xFF2563EB),
            LiteralTokenPair("dich", "you", 0xFF10B981),
            LiteralTokenPair("morgen", "tomorrow", 0xFFD97706),
            LiteralTokenPair("an.", "on/up.", 0xFF2563EB),
        ),
        note = "The verb 'anrufen' splits into a sentence bracket: 'rufe' stays in position 2, while 'an' flies to the very end.",
    ),
    LiteralSentenceItem(
        id = "lit_2",
        level = "A1",
        patternTag = "Dative Idiom",
        fullDe = "Mir ist kalt.",
        naturalEn = "I am cold.",
        tokens = listOf(
            LiteralTokenPair("Mir", "to-me", 0xFF10B981),
            LiteralTokenPair("ist", "is", 0xFF2563EB),
            LiteralTokenPair("kalt.", "cold.", 0xFFD97706),
        ),
        note = "Saying 'Ich bin kalt' means you have a cold personality. For temperature, German uses dative 'Mir ist kalt'.",
    ),
    LiteralSentenceItem(
        id = "lit_3",
        level = "A2",
        patternTag = "Modal Verb Bracket",
        fullDe = "Morgen muss ich früh aufstehen.",
        naturalEn = "Tomorrow I have to wake up early.",
        tokens = listOf(
            LiteralTokenPair("Morgen", "Tomorrow", 0xFFD97706),
            LiteralTokenPair("muss", "must", 0xFF2563EB),
            LiteralTokenPair("ich", "I", 0xFF64748B),
            LiteralTokenPair("früh", "early", 0xFFD97706),
            LiteralTokenPair("aufstehen.", "up-stand.", 0xFF2563EB),
        ),
        note = "Because 'Morgen' takes position 1, the verb 'muss' MUST stay in position 2 (V2 inversion), pushing 'ich' after it.",
    ),
    LiteralSentenceItem(
        id = "lit_4",
        level = "B1",
        patternTag = "Weil Kick-to-End",
        fullDe = "Ich bleibe zu Hause, weil es stark regnet.",
        naturalEn = "I'm staying home because it's raining heavily.",
        tokens = listOf(
            LiteralTokenPair("Ich bleibe", "I stay", 0xFF64748B),
            LiteralTokenPair("zu Hause,", "at home,", 0xFFD97706),
            LiteralTokenPair("weil", "because", 0xFF7C3AED),
            LiteralTokenPair("es", "it", 0xFF64748B),
            LiteralTokenPair("stark", "strongly", 0xFFD97706),
            LiteralTokenPair("regnet.", "rains.", 0xFF2563EB),
        ),
        note = "Subordinating conjunctions (weil, dass, obwohl, wenn) always push the conjugated verb to the end of the clause.",
    ),
    LiteralSentenceItem(
        id = "lit_5",
        level = "B2",
        patternTag = "Time-Manner-Place (TeKaMoLo)",
        fullDe = "Ich fahre heute wegen des Regens mit dem Bus zur Arbeit.",
        naturalEn = "I'm taking the bus to work today because of the rain.",
        tokens = listOf(
            LiteralTokenPair("Ich fahre", "I go", 0xFF2563EB),
            LiteralTokenPair("heute", "today (T)", 0xFFD97706),
            LiteralTokenPair("wegen des Regens", "due to rain (K)", 0xFF7C3AED),
            LiteralTokenPair("mit dem Bus", "by bus (M)", 0xFF10B981),
            LiteralTokenPair("zur Arbeit.", "to work (L).", 0xFFEC4899),
        ),
        note = "Default German adverb order follows TeKaMoLo: Temporal → Kausal → Modal → Lokal.",
    ),
    LiteralSentenceItem(
        id = "lit_6",
        level = "B2",
        patternTag = "Dative + Reflexive",
        fullDe = "Ich habe mir ein neues Fahrrad gekauft.",
        naturalEn = "I bought myself a new bicycle.",
        tokens = listOf(
            LiteralTokenPair("Ich", "I", 0xFF64748B),
            LiteralTokenPair("habe", "have", 0xFF2563EB),
            LiteralTokenPair("mir", "for-myself", 0xFF10B981),
            LiteralTokenPair("ein neues Fahrrad", "a new bike", 0xFFD97706),
            LiteralTokenPair("gekauft.", "bought.", 0xFF2563EB),
        ),
        note = "In Perfekt tense, 'haben' sits in V2 while the past participle 'gekauft' closes the bracket.",
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiteralBreakdownScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var showLiteral by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Literal Word Breakdown",
            subtitle = "Mango-style · See German word order literally",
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
                        selected = showLiteral,
                        onClick = { showLiteral = true },
                        label = { Text(com.example.core.tr("Literal Breakdown ON")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("literal_toggle_on"),
                    )
                    FilterChip(
                        selected = !showLiteral,
                        onClick = { showLiteral = false },
                        label = { Text(com.example.core.tr("Natural Only")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("literal_toggle_off"),
                    )
                }
            }

            items(literalSentences, key = { it.id }) { item ->
                EditorialCard(modifier = Modifier.fillMaxWidth().testTag("literal_card_${item.id}")) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    "${item.level} · ${item.patternTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            IconButton(onClick = { onSpeak(item.fullDe) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear sentence")
                            }
                        }

                        Text(item.fullDe, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(item.naturalEn, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (showLiteral) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                item.tokens.forEach { tok ->
                                    val c = Color(tok.roleColorHex)
                                    Surface(
                                        color = c.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(tok.german, style = MaterialTheme.typography.labelLarge, color = c, fontWeight = FontWeight.Bold)
                                            Text(tok.literal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
