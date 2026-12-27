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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private data class GenderItem(val noun: String, val article: String, val meaning: String, val ruleHint: String)

private val builtinGenderItems = listOf(
    GenderItem("Freiheit", "die", "freedom", "Nouns ending in -heit are always die"),
    GenderItem("Zeitung", "die", "newspaper", "Nouns ending in -ung are always die"),
    GenderItem("Möglichkeit", "die", "possibility", "Nouns ending in -keit are always die"),
    GenderItem("Mädchen", "das", "girl", "Diminutives ending in -chen are always das"),
    GenderItem("Fräulein", "das", "young woman", "Diminutives ending in -lein are always das"),
    GenderItem("Tourismus", "der", "tourism", "Nouns ending in -ismus are always der"),
    GenderItem("Frühling", "der", "spring", "Seasons & -ling endings are der"),
    GenderItem("Lehrer", "der", "male teacher", "Agent nouns ending in -er are usually der"),
    GenderItem("Wohnung", "die", "apartment", "Nouns ending in -ung are always die"),
    GenderItem("Gesundheit", "die", "health", "Nouns ending in -heit are always die"),
    GenderItem("Eigentum", "das", "property", "Nouns ending in -tum are usually das"),
    GenderItem("Museum", "das", "museum", "Loanwords ending in -um are usually das"),
    GenderItem("Bäckerei", "die", "bakery", "Nouns ending in -ei are always die"),
    GenderItem("Bahnhof", "der", "train station", "Compound noun takes gender of der Hof"),
    GenderItem("Geburtstag", "der", "birthday", "Days & compounds ending in -tag are der"),
    GenderItem("Universität", "die", "university", "Nouns ending in -tät are always die"),
    GenderItem("Kultur", "die", "culture", "Nouns ending in -ur are mostly die"),
    GenderItem("Instrument", "das", "instrument", "Loanwords ending in -ment are usually das"),
)

@Composable
fun ArticleGenderGameScreen(
    vocab: List<VocabEntry>,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    val pool = remember(vocab) {
        val fromVocab = vocab.filter { it.article.lowercase() in listOf("der", "die", "das") }
            .map { GenderItem(it.german, it.article.lowercase(), it.meaningEn, "Remember article + noun together (${it.article} ${it.german})") }
        (builtinGenderItems + fromVocab).distinctBy { it.noun.lowercase() }.shuffled()
    }

    var idx by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember { mutableIntStateOf(0) }
    var lastResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var timeLeft by remember { mutableIntStateOf(60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (timeLeft > 0 && running) {
            delay(1000L)
            timeLeft--
        }
        if (timeLeft == 0) {
            running = false
            onRecordMinutes(1)
        }
    }

    val current = pool[idx % pool.size]

    fun pick(choice: String) {
        if (!running) running = true
        val ok = choice == current.article
        answered++
        if (ok) {
            streak++
            if (streak > bestStreak) bestStreak = streak
            score += 10 + (streak.coerceAtMost(5) * 2)
            lastResult = true to "✓ ${current.article} ${current.noun} — ${current.ruleHint}"
            onSpeak("${current.article} ${current.noun}", 1.0f)
        } else {
            streak = 0
            lastResult = false to "✗ ${current.article} ${current.noun} (${current.ruleHint})"
            LearnerExtrasStore.recordMistake(
                prefs = extrasPrefs,
                source = "Article Game",
                prompt = current.noun,
                wrongAnswer = "$choice ${current.noun}",
                correctAnswer = "${current.article} ${current.noun}",
                tip = current.ruleHint,
            )
        }
        idx++
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "der / die / das Speed Game",
            subtitle = "Score: $score · Best streak: $bestStreak · ${timeLeft}s",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.trf("Streak {1}", streak), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.Center) {
                            Text(com.example.core.trf("Timer: {1}s", timeLeft), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            if (timeLeft == 0) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(com.example.core.tr("Round Complete!"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(com.example.core.trf("Score: {1} · Answered: {2} · Best streak: {3}", score, answered, bestStreak), style = MaterialTheme.typography.bodyMedium)
                            Text(com.example.core.tr("Any missed nouns were saved to your Mistake Notebook."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = { score = 0; answered = 0; streak = 0; timeLeft = 60; lastResult = null; running = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) { Text(com.example.core.tr("Play Again (60s)")) }
                        }
                    }
                }
            } else {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("___ ${current.noun}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onSpeak(current.noun, 0.9f) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen")
                                }
                            }
                            Text(current.meaning, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { pick("der") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(56.dp).testTag("gender_btn_der"),
                                ) { Text("der", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                Button(
                                    onClick = { pick("die") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48), contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(56.dp).testTag("gender_btn_die"),
                                ) { Text("die", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                Button(
                                    onClick = { pick("das") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669), contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(56.dp).testTag("gender_btn_das"),
                                ) { Text("das", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            lastResult?.let { (ok, msg) ->
                item {
                    Surface(
                        color = if (ok) Color(0xFF059669).copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(msg, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(com.example.core.tr("Quick Ending Cheat Sheet"), style = MaterialTheme.typography.titleSmall)
                        Text(com.example.core.tr("der (blue): -er, -ling, -ismus, -or, days & seasons"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(com.example.core.tr("die (rose): -ung, -heit, -keit, -schaft, -tät, -ei"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(com.example.core.tr("das (green): -chen, -lein, -ment, -um, -tum"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
