package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private data class SprintWord(
    val article: String, // "der", "die", "das", ""
    val german: String,
    val meaning: String,
)

private data class SprintTopicPack(
    val id: String,
    val title: String,
    val emoji: String,
    val accentHex: Long,
    val words: List<SprintWord>,
)

private val topicSprintPacks = listOf(
    SprintTopicPack(
        id = "sp_kitchen",
        title = "Kitchen & Cooking",
        emoji = "🍳",
        accentHex = 0xFFEA580C,
        words = listOf(
            SprintWord("der", "Topf", "pot"),
            SprintWord("die", "Pfanne", "frying pan"),
            SprintWord("das", "Messer", "knife"),
            SprintWord("der", "Löffel", "spoon"),
            SprintWord("die", "Gabel", "fork"),
            SprintWord("der", "Teller", "plate"),
            SprintWord("die", "Tasse", "cup / mug"),
            SprintWord("der", "Kühlschrank", "fridge"),
        ),
    ),
    SprintTopicPack(
        id = "sp_office",
        title = "Work & Office",
        emoji = "💼",
        accentHex = 0xFF2563EB,
        words = listOf(
            SprintWord("der", "Termin", "appointment"),
            SprintWord("die", "Besprechung", "meeting"),
            SprintWord("der", "Bildschirm", "monitor / screen"),
            SprintWord("die", "Tastatur", "keyboard"),
            SprintWord("das", "Protokoll", "minutes / protocol"),
            SprintWord("der", "Vertrag", "contract"),
            SprintWord("die", "Frist", "deadline"),
            SprintWord("das", "Gehalt", "salary"),
        ),
    ),
    SprintTopicPack(
        id = "sp_transit",
        title = "Transit & City",
        emoji = "🚆",
        accentHex = 0xFF0D9488,
        words = listOf(
            SprintWord("der", "Bahnhof", "train station"),
            SprintWord("das", "Gleis", "platform / track"),
            SprintWord("die", "Verspätung", "delay"),
            SprintWord("der", "Ausgang", "exit"),
            SprintWord("die", "Haltestelle", "bus/tram stop"),
            SprintWord("die", "Fahrkarte", "ticket"),
            SprintWord("der", "Umstieg", "transfer"),
            SprintWord("die", "Kreuzung", "intersection"),
        ),
    ),
    SprintTopicPack(
        id = "sp_weather",
        title = "Weather & Seasons",
        emoji = "🌦️",
        accentHex = 0xFF7C3AED,
        words = listOf(
            SprintWord("das", "Gewitter", "thunderstorm"),
            SprintWord("der", "Nebel", "fog"),
            SprintWord("die", "Sonne", "sun"),
            SprintWord("der", "Schnee", "snow"),
            SprintWord("die", "Wolke", "cloud"),
            SprintWord("der", "Sturm", "storm"),
            SprintWord("der", "Frühling", "spring"),
            SprintWord("der", "Herbst", "autumn"),
        ),
    ),
    SprintTopicPack(
        id = "sp_emotions",
        title = "Emotions & Mind",
        emoji = "💬",
        accentHex = 0xFFDB2777,
        words = listOf(
            SprintWord("die", "Freude", "joy"),
            SprintWord("die", "Geduld", "patience"),
            SprintWord("die", "Angst", "fear / anxiety"),
            SprintWord("die", "Neugier", "curiosity"),
            SprintWord("der", "Stolz", "pride"),
            SprintWord("die", "Hoffnung", "hope"),
            SprintWord("der", "Zweifel", "doubt"),
            SprintWord("die", "Erleichterung", "relief"),
        ),
    ),
    SprintTopicPack(
        id = "sp_health",
        title = "Health & Body",
        emoji = "🩺",
        accentHex = 0xFF16A34A,
        words = listOf(
            SprintWord("das", "Fieber", "fever"),
            SprintWord("der", "Husten", "cough"),
            SprintWord("die", "Apotheke", "pharmacy"),
            SprintWord("das", "Rezept", "prescription"),
            SprintWord("die", "Erkältung", "cold (illness)"),
            SprintWord("der", "Schmerz", "pain"),
            SprintWord("die", "Krankenkasse", "health insurance"),
            SprintWord("die", "Impfung", "vaccination"),
        ),
    ),
)

private fun sprintArticleColor(article: String): Color = when (article.lowercase()) {
    "der" -> Color(0xFF3B82F6)
    "die" -> Color(0xFFEC4899)
    "das" -> Color(0xFF10B981)
    else -> Color(0xFF6B7280)
}

@Composable
fun TopicSprintsScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gamPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var activePack by remember { mutableStateOf<SprintTopicPack?>(null) }
    var remainingSec by remember { mutableIntStateOf(300) }
    var running by remember { mutableStateOf(false) }
    var wordIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var xpAwarded by remember { mutableStateOf(false) }
    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(gamPrefs)) }

    LaunchedEffect(running, activePack) {
        while (running && activePack != null && remainingSec > 0) {
            delay(1000)
            remainingSec -= 1
            if (remainingSec == 0) {
                running = false
            }
        }
    }

    val pack = activePack
    if (pack == null) {
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        ) {
            SubScreenHeader(
                title = "5-Minute Topic Sprints",
                subtitle = "Drops-style rapid visual vocabulary · $totalXp XP",
                onBack = onBack,
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionHeading("Pick a 5-minute sprint")
                }
                items(topicSprintPacks, key = { it.id }) { item ->
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth().testTag("sprint_pack_${item.id}"),
                        onClick = {
                            activePack = item
                            remainingSec = 300
                            running = true
                            wordIndex = 0
                            score = 0
                            answered = 0
                            feedback = null
                            xpAwarded = false
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                color = Color(item.accentHex).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(item.emoji, style = MaterialTheme.typography.headlineSmall)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(com.example.core.tr(item.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    com.example.core.trf("{1} core words · color-coded der/die/das", item.words.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Start sprint", tint = Color(item.accentHex))
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
        return
    }

    val finished = !running && (remainingSec == 0 || answered >= pack.words.size)
    if (finished && !xpAwarded) {
        xpAwarded = true
        val gained = (score * 8).coerceAtLeast(10)
        totalXp = LearnerGamificationStore.awardActivityXp(gamPrefs, gained, "q_review", score.coerceAtLeast(1))
        onRecordMinutes(((300 - remainingSec) / 60).coerceAtLeast(1))
    }

    val currentWord = pack.words[wordIndex % pack.words.size]
    val options = remember(pack.id, wordIndex) {
        val distractors = pack.words.filter { it.german != currentWord.german }.shuffled().take(3)
        (distractors + currentWord).shuffled()
    }
    val accent = Color(pack.accentHex)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mins = remainingSec / 60
    val secs = remainingSec % 60

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "${pack.emoji} ${pack.title}",
            subtitle = "Score: $score / $answered · $totalXp XP",
            onBack = { activePack = null; running = false },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Countdown Ring
            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * (remainingSec / 300f).coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Text(
                    String.format("%d:%02d", mins, secs),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (finished) {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        Text(com.example.core.tr("Sprint Complete!"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(com.example.core.trf("You nailed {1} out of {2} words.", score, answered), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { activePack = null },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("sprint_back_topics_btn"),
                            ) {
                                Text(com.example.core.tr("Topics"))
                            }
                            Button(
                                onClick = {
                                    remainingSec = 300
                                    running = true
                                    wordIndex = 0
                                    score = 0
                                    answered = 0
                                    feedback = null
                                    xpAwarded = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("sprint_replay_btn"),
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr("Replay"))
                            }
                        }
                    }
                }
            } else {
                val genderColor = sprintArticleColor(currentWord.article)
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = genderColor.copy(alpha = 0.12f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = genderColor.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                currentWord.article.ifBlank { "word" }.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = genderColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            "${currentWord.article} ${currentWord.german}".trim(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        IconButton(
                            onClick = { onSpeak("${currentWord.article} ${currentWord.german}".trim()) },
                            modifier = Modifier.testTag("sprint_speak_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear German word", tint = genderColor)
                        }
                    }
                }

                if (feedback != null) {
                    Text(
                        feedback.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (feedback?.startsWith("Correct") == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { option ->
                                OutlinedButton(
                                    onClick = {
                                        val isRight = option.german == currentWord.german
                                        answered += 1
                                        if (isRight) {
                                            score += 1
                                            feedback = "Correct! ${currentWord.article} ${currentWord.german} = ${currentWord.meaning}"
                                        } else {
                                            feedback = "Actually: ${currentWord.article} ${currentWord.german} = ${currentWord.meaning}"
                                            LearnerExtrasStore.recordMistake(
                                                prefs = extrasPrefs,
                                                source = "Topic Sprint",
                                                prompt = "${currentWord.article} ${currentWord.german}".trim(),
                                                wrongAnswer = option.meaning,
                                                correctAnswer = currentWord.meaning,
                                                tip = "${pack.title} sprint",
                                            )
                                        }
                                        if (answered >= pack.words.size) {
                                            running = false
                                        } else {
                                            wordIndex += 1
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .testTag("sprint_opt_${option.german}"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(option.meaning, textAlign = TextAlign.Center, maxLines = 2)
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        com.example.core.trf("Word {1} of {2}", wordIndex + 1, pack.words.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
