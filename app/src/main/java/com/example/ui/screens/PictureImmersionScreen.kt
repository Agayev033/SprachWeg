package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class PictureConcept(
    val id: String,
    val emoji: String,
    val germanPhrase: String,
    val category: String,
)

private val pictureConceptsBank = listOf(
    PictureConcept("p_apple", "🍎", "der Apfel", "Nouns"),
    PictureConcept("p_bread", "🍞", "das Brot", "Nouns"),
    PictureConcept("p_coffee", "☕", "der Kaffee", "Nouns"),
    PictureConcept("p_train", "🚆", "der Zug", "Nouns"),
    PictureConcept("p_house", "🏠", "das Haus", "Nouns"),
    PictureConcept("p_dog", "🐕", "der Hund", "Nouns"),
    PictureConcept("p_rain", "🌧️", "Es regnet", "Actions"),
    PictureConcept("p_sun", "☀️", "Die Sonne scheint", "Actions"),
    PictureConcept("p_sleep", "😴", "Er schläft", "Actions"),
    PictureConcept("p_run", "🏃", "Sie rennt", "Actions"),
    PictureConcept("p_read", "📖", "Er liest", "Actions"),
    PictureConcept("p_cook", "🍳", "Sie kocht", "Actions"),
    PictureConcept("p_bike", "🚲", "das Fahrrad", "Objects"),
    PictureConcept("p_book", "📚", "die Bücher", "Objects"),
    PictureConcept("p_clock", "🕒", "die Uhr", "Objects"),
    PictureConcept("p_key", "🔑", "der Schlüssel", "Objects"),
)

@Composable
fun PictureImmersionScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var lastStatus by remember { mutableStateOf<Boolean?>(null) }

    val target = pictureConceptsBank[round % pictureConceptsBank.size]
    val gridOptions = remember(round) {
        val distractors = pictureConceptsBank.filter { it.id != target.id }.shuffled().take(3)
        (distractors + target).shuffled()
    }

    LaunchedEffect(round) {
        onSpeak(target.germanPhrase)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Picture Immersion",
            subtitle = "Rosetta Stone-style · Zero translation · Score $score",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        target.germanPhrase,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { onSpeak(target.germanPhrase) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("picture_replay_audio_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Hören")
                    }
                }
            }

            if (lastStatus != null) {
                Surface(
                    color = if (lastStatus == true) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        if (lastStatus == true) "Richtig! · Serie: $streak" else "Nochmal versuchen!",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                gridOptions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { concept ->
                            OutlinedCard(
                                onClick = {
                                    if (concept.id == target.id) {
                                        score += 1
                                        streak += 1
                                        lastStatus = true
                                        LearnerGamificationStore.awardActivityXp(gPrefs, 8, "q_listen", 1)
                                        if (score % 5 == 0) onRecordMinutes(1)
                                        round += 1
                                    } else {
                                        streak = 0
                                        lastStatus = false
                                        onSpeak(concept.germanPhrase)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(144.dp)
                                    .testTag("picture_tile_${concept.id}"),
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        concept.emoji,
                                        fontSize = 58.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
