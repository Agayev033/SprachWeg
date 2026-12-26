package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class DrillQuestion(
    val category: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

private val categories = listOf(
    "Präsens",
    "Präteritum",
    "Perfekt",
    "Konjunktiv II",
    "Separable Verbs",
    "Adjective Endings",
)

private val drillBank = listOf(
    // Präsens
    DrillQuestion("Präsens", "du ___ (fahren) morgen nach Berlin.", listOf("fahrst", "fährst", "fahren", "fährt"), 1, "Strong verb 'fahren' takes vowel change a → ä in 2nd/3rd person singular."),
    DrillQuestion("Präsens", "er ___ (lesen) jeden Abend ein Buch.", listOf("lest", "liest", "lese", "lesen"), 1, "Stem vowel e → ie for 'du/er/sie/es' in 'lesen'."),
    DrillQuestion("Präsens", "wir ___ (arbeiten) im Zentrum.", listOf("arbeiten", "arbeitet", "arbeitest", "arbeite"), 0, "Plural 'wir' always matches the infinitive ending -en."),
    // Präteritum
    DrillQuestion("Präteritum", "Gestern ___ (sein) das Wetter wunderbar.", listOf("war", "ist", "waren", "seid"), 0, "'sein' in simple past: ich/er/sie/es war."),
    DrillQuestion("Präteritum", "Ich ___ (haben) leider keine Zeit.", listOf("habe", "hatte", "hattest", "gehabt"), 1, "'haben' in Präteritum: ich/er/sie/es hatte."),
    DrillQuestion("Präteritum", "Sie ___ (gehen) schnell nach Hause.", listOf("geht", "ging", "gegangen", "gehen"), 1, "Strong verb 'gehen' forms Präteritum 'ging'."),
    // Perfekt
    DrillQuestion("Perfekt", "Wir ___ nach München ___ (fahren).", listOf("haben … gefahren", "sind … gefahren", "sind … gefahrt", "haben … gefährt"), 1, "Verbs of movement ('fahren') take 'sein' as auxiliary in Perfekt."),
    DrillQuestion("Perfekt", "Ich ___ den ganzen Text ___ (verstehen).", listOf("habe … verstanden", "bin … verstanden", "habe … geverstanden", "habe … versteht"), 0, "Inseparable prefix 'ver-' takes NO 'ge-' in the past participle."),
    DrillQuestion("Perfekt", "Er ___ lange im Café ___ (bleiben).", listOf("hat … geblieben", "ist … geblieben", "hat … gebleibt", "ist … gebleibt"), 1, "'bleiben' takes 'sein' as auxiliary despite no movement."),
    // Konjunktiv II
    DrillQuestion("Konjunktiv II", "___ Sie mir bitte helfen? (höflich)", listOf("Können", "Könnten", "Konnten", "Kannst"), 1, "Polite requests use Konjunktiv II: 'Könnten Sie…?'"),
    DrillQuestion("Konjunktiv II", "Ich ___ gern einen Espresso.", listOf("hätte", "habe", "hatte", "wäre"), 0, "Polite ordering uses 'hätte gern' (Konjunktiv II of haben)."),
    DrillQuestion("Konjunktiv II", "Wenn ich Zeit hätte, ___ ich mehr lesen.", listOf("würde", "werde", "wurde", "bin"), 0, "Unreal present conditional uses 'würde + Infinitiv'."),
    // Separable Verbs
    DrillQuestion("Separable Verbs", "Der Zug ___ um 8 Uhr ___. (abfahren)", listOf("abfährt … /", "fährt … ab", "fährst … ab", "abfahrt … /"), 1, "In a main clause, separable prefix 'ab-' moves to the end."),
    DrillQuestion("Separable Verbs", "Ich ___ dich morgen ___. (anrufen)", listOf("anrufe … /", "rufe … an", "rufst … an", "anrufen … /"), 1, "Conjugated verb 'rufe' stays in Position 2; 'an' goes last."),
    DrillQuestion("Separable Verbs", "Er ___ früh ___. (aufstehen)", listOf("aufsteht … /", "steht … auf", "stehst … auf", "aufstehen … /"), 1, "'aufstehen' splits in present tense: 'steht … auf'."),
    // Adjective Endings
    DrillQuestion("Adjective Endings", "Das ist ein ___ Buch. (neu, Nom.)", listOf("neue", "neues", "neuer", "neuen"), 1, "After indefinite 'ein' with neuter Nominative, add -es ('ein neues Buch')."),
    DrillQuestion("Adjective Endings", "Ich trinke den ___ Kaffee. (schwarz, Akk.)", listOf("schwarze", "schwarzen", "schwarzer", "schwarzes"), 1, "After definite article in masculine Accusative ('den'), add -en."),
    DrillQuestion("Adjective Endings", "Wir helfen der ___ Frau. (alt, Dat.)", listOf("alte", "alten", "alter", "altes"), 1, "Dative singular with definite article always takes weak ending -en."),
)

@Composable
fun ConjugationTrainerScreen(
    onBack: () -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    var selectedCat by remember { mutableStateOf(categories.first()) }
    val items = remember(selectedCat) { drillBank.filter { it.category == selectedCat } }
    var idx by remember(selectedCat) { mutableIntStateOf(0) }
    var picked by remember(selectedCat, idx) { mutableIntStateOf(-1) }
    var correct by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    val q = items[idx % items.size]

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Conjugation & Cases",
            subtitle = if (total == 0) "Interactive German verb & declension drills" else "Score: $correct / $total (${(correct * 100 / total)}%)",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("conj_cat_${cat.lowercase().replace(" ", "_")}"),
                        )
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${q.category} · ${(idx % items.size) + 1}/${items.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(q.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        q.options.forEachIndexed { oIdx, opt ->
                            val isSelected = picked == oIdx
                            val isRight = oIdx == q.correctIndex
                            val bg = when {
                                picked < 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                isRight -> MaterialTheme.colorScheme.primaryContainer
                                isSelected && !isRight -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                onClick = {
                                    if (picked < 0) {
                                        picked = oIdx
                                        total++
                                        if (oIdx == q.correctIndex) correct++
                                        if (total % 5 == 0) onRecordMinutes(2)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("conj_opt_$oIdx"),
                            ) {
                                Text(opt, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        if (picked >= 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    (if (picked == q.correctIndex) "✓ Correct! " else "✗ Answer: ${q.options[q.correctIndex]}. ") + q.explanation,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Button(
                                onClick = { idx++; picked = -1 },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("conj_next_btn"),
                            ) { Text("Next Question →") }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
