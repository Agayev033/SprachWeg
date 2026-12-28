package com.example.ui.screens

import com.example.core.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.VocabEntry
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class VerbRow(
    val infinitive: String,
    val meaningEn: String,
    val meaningAz: String,
    val meaningTr: String,
    val level: String,
    val praesensIch: String,
    val praesensDu: String,
    val praesensEr: String,
    val perfekt: String,
    val praeteritum: String,
    val konjunktiv: String,
    val note: String,
)

private val verbBank = listOf(
    VerbRow("sein", "to be", "olmaq", "olmak", "A0", "bin", "bist", "ist", "ist gewesen", "war", "wäre", "Core irregular auxiliary"),
    VerbRow("haben", "to have", "malik olmaq", "sahip olmak", "A0", "habe", "hast", "hat", "hat gehabt", "hatte", "hätte", "Core auxiliary for Perfekt"),
    VerbRow("werden", "to become", "olmaq / çevrilmək", "olmak / dönüşmek", "A1", "werde", "wirst", "wird", "ist geworden", "wurde", "würde", "Used for Futur & Passiv"),
    VerbRow("können", "can / to be able", "bacarmaq", "yapabilmek", "A1", "kann", "kannst", "kann", "hat gekonnt", "konnte", "könnte", "Modal verb (verb-final infinitive)"),
    VerbRow("müssen", "must / have to", "məcbur olmaq", "zorunda olmak", "A1", "muss", "musst", "muss", "hat gemusst", "musste", "müsste", "Modal verb — umlaut drops in singular"),
    VerbRow("gehen", "to go", "getmək", "gitmek", "A1", "gehe", "gehst", "geht", "ist gegangen", "ging", "ginge", "Uses sein in Perfekt"),
    VerbRow("fahren", "to drive / travel", "sürmək / getmək", "sürmek / gitmek", "A1", "fahre", "fährst", "fährt", "ist gefahren", "fuhr", "führe", "Vowel change a→ä in du/er"),
    VerbRow("sprechen", "to speak", "danışmaq", "konuşmak", "A1", "spreche", "sprichst", "spricht", "hat gesprochen", "sprach", "spräche", "Vowel change e→i in du/er"),
    VerbRow("einkaufen", "to shop (separable)", "alış-veriş etmək", "alışveriş yapmak", "A2", "kaufe ein", "kaufst ein", "kauft ein", "hat eingekauft", "kaufte ein", "kaufte ein", "Prefix ein- splits to end"),
    VerbRow("anrufen", "to call (separable)", "zəng etmək", "aramak", "A2", "rufe an", "rufst an", "ruft an", "hat angerufen", "rief an", "riefe an", "Takes Akkusativ + prefix splits"),
    VerbRow("finden", "to find", "tapmaq", "bulmak", "A1", "finde", "findest", "findet", "hat gefunden", "fand", "fände", "Strong stem change i→a→u"),
    VerbRow("nehmen", "to take", "götürmək", "almak", "A1", "nehme", "nimmst", "nimmt", "hat genommen", "nahm", "nähme", "Irregular du/er: nimmst/nimmt"),
)

private data class SentencePuzzle(
    val level: String,
    val hintEn: String,
    val hintAz: String,
    val hintTr: String,
    val rule: String,
    val orderedWords: List<String>,
)

private val sentencePuzzles = listOf(
    SentencePuzzle("A1", "I drink coffee in the morning.", "Səhər qəhvə içirəm.", "Sabah kahve içerim.", "V2 rule: finite verb stays in position 2.", listOf("Morgens", "trinke", "ich", "einen", "Kaffee")),
    SentencePuzzle("A1", "She buys bread at the bakery.", "O, çörəkxanada çörək alır.", "O, fırında ekmek alıyor.", "Separable verb prefix moves to end.", listOf("Sie", "kauft", "beim", "Bäcker", "Brot", "ein")),
    SentencePuzzle("A2", "I stay home because I am tired.", "Yorğun olduğum üçün evdə qalıram.", "Yorgun olduğum için evde kalıyorum.", "Subordinating 'weil' sends verb to end.", listOf("Ich", "bleibe", "zu", "Hause,", "weil", "ich", "müde", "bin")),
    SentencePuzzle("A2", "Yesterday we went to Berlin.", "Dünən biz Berlinə getdik.", "Dün Berlin'e gittik.", "Perfekt bracket: sein/haben in pos 2, participle at end.", listOf("Gestern", "sind", "wir", "nach", "Berlin", "gefahren")),
    SentencePuzzle("B1", "I think that German is logical.", "Düşünürəm ki, alman dili məntiqlidir.", "Almancanın mantıklı olduğunu düşünüyorum.", "'dass' sends the conjugated verb to the end.", listOf("Ich", "denke,", "dass", "Deutsch", "logisch", "ist")),
    SentencePuzzle("B1", "He is reading the book carefully.", "O, kitabı diqqətlə oxuyur.", "O, kitabı dikkatle okuyor.", "Akkusativ object follows the V2 verb.", listOf("Er", "liest", "das", "Buch", "sehr", "aufmerksam")),
)

private fun genderRuleHint(german: String, article: String): String {
    val lower = german.lowercase()
    return when {
        lower.endsWith("ung") || lower.endsWith("heit") || lower.endsWith("keit") || lower.endsWith("schaft") || lower.endsWith("tion") ->
            "Rule: -ung/-heit/-keit/-schaft/-tion are always die."
        lower.endsWith("chen") || lower.endsWith("lein") || lower.endsWith("ment") || lower.endsWith("um") ->
            "Rule: -chen/-lein/-ment/-um are always das."
        lower.endsWith("ling") || lower.endsWith("ismus") || lower.endsWith("ig") || lower.endsWith("or") ->
            "Rule: -ling/-ismus/-ig/-or are almost always der."
        article == "der" -> "Masculine noun — memorize with blue tag (der)."
        article == "die" -> "Feminine noun — memorize with coral tag (die)."
        else -> "Neuter noun — memorize with green tag (das)."
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrillsScreen(
    vocab: List<VocabEntry>,
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenCheatSheet: () -> Unit,
    onRecordDrillMinutes: (Int) -> Unit = {},
) {
    BackHandler { onBack() }
    var tab by remember { mutableStateOf("articles") }

    // Article Drill State
    val nouns = remember(vocab) {
        vocab.filter { it.article.lowercase() in listOf("der", "die", "das") }.ifEmpty {
            listOf(
                VocabEntry(
                    id = "d_1", german = "Haus", article = "das", gender = "n", plural = "Häuser",
                    wordClass = "noun", ipa = "/haʊs/", cefrLevel = "A0", category = "Core",
                    meaningEn = "house", meaningAz = "ev", meaningTr = "ev",
                    exampleDe = "Das Haus ist groß.", exampleEn = "The house is big.",
                    exampleAz = "Ev böyükdür.", exampleTr = "Ev büyük.",
                ),
                VocabEntry(
                    id = "d_2", german = "Bahnhof", article = "der", gender = "m", plural = "Bahnhöfe",
                    wordClass = "noun", ipa = "/ˈbaːnhoːf/", cefrLevel = "A1", category = "Core",
                    meaningEn = "train station", meaningAz = "vağzal", meaningTr = "tren istasyonu",
                    exampleDe = "Der Bahnhof ist nah.", exampleEn = "The station is close.",
                    exampleAz = "Vağzal yaxındır.", exampleTr = "İstasyon yakın.",
                ),
                VocabEntry(
                    id = "d_3", german = "Straße", article = "die", gender = "f", plural = "Straßen",
                    wordClass = "noun", ipa = "/ˈʃtʁaːsə/", cefrLevel = "A1", category = "Core",
                    meaningEn = "street", meaningAz = "küçə", meaningTr = "cadde",
                    exampleDe = "Die Straße ist ruhig.", exampleEn = "The street is quiet.",
                    exampleAz = "Küçə sakitdir.", exampleTr = "Cadde sakin.",
                ),
            )
        }
    }
    var nounIdx by remember { mutableIntStateOf(0) }
    var chosenArticle by remember { mutableStateOf<String?>(null) }
    var articleScore by remember { mutableIntStateOf(0) }
    var articleAttempts by remember { mutableIntStateOf(0) }
    var articleStreak by remember { mutableIntStateOf(0) }

    // Verb Conjugation State
    var selectedTense by remember { mutableStateOf("Präsens") }
    var quizModeVerb by remember { mutableStateOf(false) }
    var verbQuizIdx by remember { mutableIntStateOf(0) }
    var verbAnswerPicked by remember { mutableStateOf<String?>(null) }

    // Sentence Builder State
    var puzzleIdx by remember { mutableIntStateOf(0) }
    val currentPuzzle = sentencePuzzles[puzzleIdx % sentencePuzzles.size]
    val shuffledBank = remember(puzzleIdx) {
        val list = currentPuzzle.orderedWords.toMutableList()
        if (list.size > 2) {
            list.rotateRightForSeed(puzzleIdx + 1)
        }
        list.reversed()
    }
    var pickedIndices by remember(puzzleIdx) { mutableStateOf<List<Int>>(emptyList()) }
    var puzzleChecked by remember(puzzleIdx) { mutableStateOf<Boolean?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = pickLocalized(supportLanguage, "Grammar Drills", "Qrammatika məşqləri", "Dilbilgisi Alıştırmaları"),
            subtitle = pickLocalized(supportLanguage, "der/die/das · Conjugations · Sentence builder", "Artikllar · Feil halları · Cümlə qurma", "Artikeller · Fiil çekimleri · Cümle kurma"),
            onBack = onBack,
            trailing = {
                IconButton(onClick = onOpenCheatSheet, modifier = Modifier.testTag("drills_cheat_sheet_btn")) {
                    Icon(Icons.Filled.MenuBook, contentDescription = "Grammar cheat sheet")
                }
            },
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = tab == "articles", onClick = { tab = "articles" }, label = { Text("der / die / das") }, modifier = Modifier.testTag("drills_tab_articles"))
            FilterChip(selected = tab == "verbs", onClick = { tab = "verbs" }, label = { Text(pickLocalized(supportLanguage, "Verbs", "Feillər", "Fiiller")) }, modifier = Modifier.testTag("drills_tab_verbs"))
            FilterChip(selected = tab == "sentences", onClick = { tab = "sentences" }, label = { Text(pickLocalized(supportLanguage, "Word Order", "Cümlə sırası", "Cümle Sırası")) }, modifier = Modifier.testTag("drills_tab_sentences"))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                "articles" -> {
                    val current = nouns[nounIdx % nouns.size]
                    val targetArt = current.article.lowercase()
                    item {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    CefrBadge(current.cefrLevel)
                                    Text(com.example.core.trf("Score: {1}/{2} · Streak: {3}", articleScore, articleAttempts, articleStreak), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    text = if (chosenArticle != null) "${current.article} ${current.german}" else "___ ${current.german}",
                                    style = MaterialTheme.typography.displayMedium,
                                )
                                Text(
                                    pickLocalized(supportLanguage, current.meaningEn, current.meaningAz, current.meaningTr),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (current.plural.isNotBlank()) {
                                    Text(com.example.core.trf("Plural: die {1}", current.plural), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(
                                        "der" to Color(0xFF1E5AA8),
                                        "die" to Color(0xFFC23B4E),
                                        "das" to Color(0xFF2D7D5B),
                                    ).forEach { (art, color) ->
                                        val isCorrect = chosenArticle != null && art == targetArt
                                        val isWrong = chosenArticle == art && art != targetArt
                                        Button(
                                            onClick = {
                                                if (chosenArticle == null) {
                                                    chosenArticle = art
                                                    articleAttempts++
                                                    if (art == targetArt) {
                                                        articleScore++
                                                        articleStreak++
                                                    } else {
                                                        articleStreak = 0
                                                    }
                                                    onSpeak("${current.article} ${current.german}")
                                                    if (articleAttempts % 5 == 0) onRecordDrillMinutes(2)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = when {
                                                    isCorrect -> Color(0xFF2D7D5B)
                                                    isWrong -> MaterialTheme.colorScheme.error
                                                    else -> color
                                                }
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).height(52.dp).testTag("drill_article_$art"),
                                        ) {
                                            Text(art, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                if (chosenArticle != null) {
                                    Surface(
                                        color = if (chosenArticle == targetArt) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                if (chosenArticle == targetArt) "Correct! ${current.article} ${current.german}" else "Answer: ${current.article} ${current.german}",
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(genderRuleHint(current.german, targetArt), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onSpeak("${current.article} ${current.german}") }, modifier = Modifier.height(48.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("Listen"))
                                        }
                                        Button(onClick = { nounIdx++; chosenArticle = null }, modifier = Modifier.height(48.dp).testTag("drill_article_next")) {
                                            Text(tr("Next noun"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "verbs" -> {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Präsens", "Perfekt", "Präteritum", "Konjunktiv II").forEach { tense ->
                                FilterChip(selected = selectedTense == tense, onClick = { selectedTense = tense; verbAnswerPicked = null }, label = { Text(tense) })
                            }
                            FilterChip(selected = quizModeVerb, onClick = { quizModeVerb = !quizModeVerb; verbAnswerPicked = null }, label = { Text(com.example.core.tr(if (quizModeVerb) "Quiz Mode" else "Tables")) })
                        }
                    }
                    if (quizModeVerb) {
                        val v = verbBank[verbQuizIdx % verbBank.size]
                        val correct = when (selectedTense) {
                            "Perfekt" -> v.perfekt
                            "Präteritum" -> v.praeteritum
                            "Konjunktiv II" -> v.konjunktiv
                            else -> "er/sie ${v.praesensEr}"
                        }
                        val distractors = verbBank.filter { it.infinitive != v.infinitive }.take(3).map { other ->
                            when (selectedTense) {
                                "Perfekt" -> other.perfekt
                                "Präteritum" -> other.praeteritum
                                "Konjunktiv II" -> other.konjunktiv
                                else -> "er/sie ${other.praesensEr}"
                            }
                        }
                        val options = (listOf(correct) + distractors).sorted()
                        item {
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(com.example.core.trf("{1} quiz · {2}", selectedTense, v.infinitive), style = MaterialTheme.typography.titleLarge)
                                    Text(pickLocalized(supportLanguage, v.meaningEn, v.meaningAz, v.meaningTr), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    options.forEach { opt ->
                                        val selected = verbAnswerPicked == opt
                                        OutlinedButton(
                                            onClick = { verbAnswerPicked = opt; onSpeak(opt) },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Text(opt + if (verbAnswerPicked != null && opt == correct) "  ✓" else if (selected) "  ✗" else "")
                                        }
                                    }
                                    if (verbAnswerPicked != null) {
                                        Button(onClick = { verbQuizIdx++; verbAnswerPicked = null }, modifier = Modifier.height(48.dp)) { Text(tr("Next verb")) }
                                    }
                                }
                            }
                        }
                    } else {
                        items(verbBank, key = { it.infinitive }) { v ->
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CefrBadge(v.level)
                                        Text(v.infinitive, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onSpeak("${v.infinitive}, ich ${v.praesensIch}, ${v.perfekt}") }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak verb")
                                        }
                                    }
                                    Text(pickLocalized(supportLanguage, v.meaningEn, v.meaningAz, v.meaningTr), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val forms = when (selectedTense) {
                                        "Perfekt" -> v.perfekt
                                        "Präteritum" -> "ich/er ${v.praeteritum}"
                                        "Konjunktiv II" -> "ich/er ${v.konjunktiv}"
                                        else -> "ich ${v.praesensIch}  ·  du ${v.praesensDu}  ·  er/sie ${v.praesensEr}"
                                    }
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(forms, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(10.dp))
                                    }
                                    Text(v.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                "sentences" -> {
                    item {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CefrBadge(currentPuzzle.level)
                                    Text(tr("Build the German sentence"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { pickedIndices = emptyList(); puzzleChecked = null }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Reset sentence")
                                    }
                                }
                                Text(pickLocalized(supportLanguage, currentPuzzle.hintEn, currentPuzzle.hintAz, currentPuzzle.hintTr), style = MaterialTheme.typography.bodyLarge)
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    FlowRow(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (pickedIndices.isEmpty()) {
                                            Text(tr("Tap words below in order…"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            pickedIndices.forEach { bankIdx ->
                                                FilterChip(
                                                    selected = true,
                                                    onClick = { pickedIndices = pickedIndices.filterNot { it == bankIdx }; puzzleChecked = null },
                                                    label = { Text(shuffledBank[bankIdx]) },
                                                )
                                            }
                                        }
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    shuffledBank.forEachIndexed { idx, word ->
                                        val used = idx in pickedIndices
                                        OutlinedButton(
                                            onClick = { if (!used) { pickedIndices = pickedIndices + idx; puzzleChecked = null } },
                                            enabled = !used,
                                            modifier = Modifier.height(48.dp),
                                        ) { Text(word) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val built = pickedIndices.map { shuffledBank[it] }
                                            val ok = built == currentPuzzle.orderedWords
                                            puzzleChecked = ok
                                            if (ok) {
                                                onSpeak(currentPuzzle.orderedWords.joinToString(" "))
                                                onRecordDrillMinutes(1)
                                            }
                                        },
                                        enabled = pickedIndices.size == currentPuzzle.orderedWords.size,
                                        modifier = Modifier.height(48.dp).testTag("drill_sentence_check"),
                                    ) { Text(tr("Check order")) }
                                    OutlinedButton(onClick = { puzzleIdx++; pickedIndices = emptyList(); puzzleChecked = null }, modifier = Modifier.height(48.dp)) { Text(tr("Next")) }
                                }
                                if (puzzleChecked != null) {
                                    Surface(
                                        color = if (puzzleChecked == true) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (puzzleChecked == true) Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text(
                                                    if (puzzleChecked == true) "Exact word order!" else "Correct: ${currentPuzzle.orderedWords.joinToString(" ")}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                            }
                                            Text(currentPuzzle.rule, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun <T> MutableList<T>.rotateRightForSeed(step: Int) {
    if (size <= 1) return
    val shift = step % size
    repeat(shift) {
        add(0, removeAt(lastIndex))
    }
}
