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

private data class PrefixInfo(
    val prefix: String,
    val separable: Boolean,
    val meaning: String,
    val exampleDe: String,
    val gloss: String,
)

private val verbPrefixesBank = listOf(
    PrefixInfo("ab-", true, "off / away / depart", "Der Zug fährt um 8 Uhr ab.", "The train departs at 8."),
    PrefixInfo("an-", true, "on / at / start", "Ich rufe dich später an.", "I'll call you later."),
    PrefixInfo("auf-", true, "up / open", "Bitte mach das Fenster auf.", "Please open the window."),
    PrefixInfo("aus-", true, "out / turn off", "Er steigt am Bahnhof aus.", "He gets off at the station."),
    PrefixInfo("ein-", true, "in / into / shop", "Wir kaufen heute ein.", "We're grocery shopping today."),
    PrefixInfo("mit-", true, "with / along", "Kommst du ins Kino mit?", "Are you coming along to the cinema?"),
    PrefixInfo("be-", false, "makes verb transitive", "Wir besuchen unsere Eltern.", "We visit our parents."),
    PrefixInfo("ver-", false, "change / mistake / away", "Er hat seinen Schlüssel vergessen.", "He forgot his key."),
    PrefixInfo("ent-", false, "away / reverse / un-", "Der Vogel entkommt.", "The bird escapes."),
    PrefixInfo("zer-", false, "break into pieces", "Das Glas zerbricht.", "The glass shatters."),
    PrefixInfo("er-", false, "achieve / result", "Sie erklärt die Aufgabe.", "She explains the task."),
    PrefixInfo("miss-", false, "wrongly / badly", "Ich habe dich missverstanden.", "I misunderstood you."),
)

@Composable
fun VerbPrefixScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var filterMode by remember { mutableStateOf("All") }
    var quizIdx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val filtered = remember(filterMode) {
        when (filterMode) {
            "Separable" -> verbPrefixesBank.filter { it.separable }
            "Inseparable" -> verbPrefixesBank.filter { !it.separable }
            else -> verbPrefixesBank
        }
    }
    val q = verbPrefixesBank[quizIdx % verbPrefixesBank.size]

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Verb Prefix Trainer",
            subtitle = "Separable (ab/an/auf) vs. Inseparable (be/ver/ent)",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(com.example.core.tr("SEPARABLE OR INSEPARABLE?"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(com.example.core.trf("Prefix: {1}  (\"{2}\")", q.prefix, q.exampleDe), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (q.separable) {
                                        feedback = "Correct! '${q.prefix}' splits off to the end (stressed)."
                                        LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                    } else {
                                        feedback = "Actually '${q.prefix}' is INSEPARABLE (never splits)."
                                    }
                                    quizIdx = (quizIdx + 1) % verbPrefixesBank.size
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("prefix_btn_sep"),
                            ) { Text(com.example.core.tr("Separable")) }
                            OutlinedButton(
                                onClick = {
                                    if (!q.separable) {
                                        feedback = "Correct! '${q.prefix}' stays glued to the verb (unstressed)."
                                        LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                    } else {
                                        feedback = "Actually '${q.prefix}' is SEPARABLE (goes to end)."
                                    }
                                    quizIdx = (quizIdx + 1) % verbPrefixesBank.size
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("prefix_btn_insep"),
                            ) { Text(com.example.core.tr("Inseparable")) }
                        }
                        if (feedback != null) {
                            Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Separable", "Inseparable").forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            item { SectionHeading("Prefix Guide (${filtered.size})") }

            items(filtered, key = { it.prefix }) { item ->
                val tint = if (item.separable) Color(0xFF10B981) else Color(0xFF8B5CF6)
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(color = tint.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                item.prefix,
                                color = tint,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${if (item.separable) "Separable" else "Inseparable"} · ${item.meaning}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${item.exampleDe} (${item.gloss})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(item.exampleDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak example", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
