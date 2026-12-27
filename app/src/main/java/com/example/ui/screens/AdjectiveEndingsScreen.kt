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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class AdjEndingRow(val kase: String, val m: String, val f: String, val n: String, val pl: String)
private data class AdjQuizPrompt(val phrase: String, val answer: String, val options: List<String>, val note: String)

private val adjTableDef = listOf(
    AdjEndingRow("Nom", "-e", "-e", "-e", "-en"),
    AdjEndingRow("Akk", "-en", "-e", "-e", "-en"),
    AdjEndingRow("Dat", "-en", "-en", "-en", "-en"),
    AdjEndingRow("Gen", "-en", "-en", "-en", "-en"),
)

private val adjTableIndef = listOf(
    AdjEndingRow("Nom", "-er", "-e", "-es", "-en"),
    AdjEndingRow("Akk", "-en", "-e", "-es", "-en"),
    AdjEndingRow("Dat", "-en", "-en", "-en", "-en"),
    AdjEndingRow("Gen", "-en", "-en", "-en", "-en"),
)

private val adjTableZero = listOf(
    AdjEndingRow("Nom", "-er", "-e", "-es", "-e"),
    AdjEndingRow("Akk", "-en", "-e", "-es", "-e"),
    AdjEndingRow("Dat", "-em", "-er", "-em", "-en"),
    AdjEndingRow("Gen", "-en", "-er", "-en", "-er"),
)

private val adjQuizBank = listOf(
    AdjQuizPrompt("der gut___ Kaffee (Nom, m)", "e", listOf("e", "en", "er", "es"), "Definite article 'der' carries the marker → adjective gets '-e'."),
    AdjQuizPrompt("ein gut___ Kaffee (Nom, m)", "er", listOf("er", "e", "en", "es"), "'ein' has no ending → adjective shows masculine '-er'."),
    AdjQuizPrompt("einen neu___ Tisch (Akk, m)", "en", listOf("en", "er", "e", "em"), "Accusative masculine ALWAYS ends in '-en'."),
    AdjQuizPrompt("ein klein___ Buch (Nom, n)", "es", listOf("es", "e", "er", "en"), "'ein' has no neuter mark → adjective takes '-es'."),
    AdjQuizPrompt("mit dem alt___ Zug (Dat, m)", "en", listOf("en", "em", "e", "er"), "All Dative/Genitive with an article take '-en'."),
    AdjQuizPrompt("kalt___ Wasser trinken (Akk, n, zero)", "es", listOf("es", "e", "en", "em"), "No article → adjective mimics 'das' → '-es'."),
)

@Composable
fun AdjectiveEndingsScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var tableMode by remember { mutableStateOf("der") }
    var qIdx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val rows = when (tableMode) {
        "ein" -> adjTableIndef
        "zero" -> adjTableZero
        else -> adjTableDef
    }
    val quiz = adjQuizBank[qIdx % adjQuizBank.size]

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Adjective Ending Decoder",
            subtitle = "der / ein / zero-article declension tables & quiz",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tableMode == "der", onClick = { tableMode = "der" }, label = { Text("der / die / das") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = tableMode == "ein", onClick = { tableMode = "ein" }, label = { Text("ein / kein / mein") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = tableMode == "zero", onClick = { tableMode = "zero" }, label = { Text(com.example.core.tr("No Article")) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(com.example.core.tr("Case"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.1f))
                            Text("M", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            Text("F", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                            Text("N", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                            Text("Pl", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        }
                        rows.forEach { r ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                    Text(r.kase, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                                    Text(r.m, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(r.f, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(r.n, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(r.pl, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeading("Quick Ending Drill") }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(quiz.phrase, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            quiz.options.forEach { opt ->
                                OutlinedButton(
                                    onClick = {
                                        if (opt == quiz.answer) {
                                            feedback = "Correct! -$opt — ${quiz.note}"
                                            LearnerGamificationStore.awardActivityXp(gPrefs, 8)
                                            onSpeak(quiz.phrase.substringBefore(" (").replace("___", opt))
                                        } else {
                                            feedback = "It's '-${quiz.answer}': ${quiz.note}"
                                        }
                                        qIdx = (qIdx + 1) % adjQuizBank.size
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("adj_opt_$opt"),
                                ) { Text("-$opt") }
                            }
                        }
                        if (feedback != null) {
                            Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
