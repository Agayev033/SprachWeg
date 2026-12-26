package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.VocabEntry
import kotlinx.coroutines.delay

@Composable
fun DeskFlashcardScreen(
    vocab: List<VocabEntry>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val fallback = remember {
        listOf(
            "der Bahnhof" to "train station",
            "die Wohnung" to "apartment",
            "das Wissen" to "knowledge",
            "die Ruhe" to "calm / quiet",
        )
    }
    var idx by remember { mutableIntStateOf(0) }
    var showMeaning by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableIntStateOf(0) } // 0 = off, 10, 20
    var remainingSec by remember { mutableIntStateOf(0) }
    var sleepExpired by remember { mutableStateOf(false) }

    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes <= 0) {
            remainingSec = 0
            sleepExpired = false
        } else {
            sleepExpired = false
            remainingSec = sleepMinutes * 60
            while (remainingSec > 0) {
                delay(1000)
                remainingSec -= 1
            }
            sleepExpired = true
        }
    }

    LaunchedEffect(idx, sleepExpired) {
        if (!sleepExpired) {
            delay(6000)
            showMeaning = true
        }
    }

    val (word, meaning) = if (vocab.isNotEmpty()) {
        val v = vocab[idx % vocab.size]
        "${v.article} ${v.german}".trim() to v.meaningEn
    } else fallback[idx % fallback.size]

    val accent = when {
        sleepExpired -> Color(0xFF4B423A)
        word.startsWith("der ") -> Color(0xFF9BC5E0)
        word.startsWith("die ") -> Color(0xFFEDA9A7)
        word.startsWith("das ") -> Color(0xFFA2CEA9)
        else -> Color(0xFFF5EFE7)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable {
                if (sleepExpired) {
                    sleepExpired = false
                    sleepMinutes = 0
                } else if (!showMeaning) {
                    showMeaning = true
                } else {
                    showMeaning = false
                    idx += 1
                }
            }
            .testTag("desk_flashcard_surface"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit desk mode", tint = Color(0xFFAA9B8B))
            }
            Text(
                text = if (sleepExpired) "GOOD NIGHT · TAP TO WAKE"
                else if (remainingSec > 0) "SLEEP IN ${remainingSec / 60}:${(remainingSec % 60).toString().padStart(2, '0')}"
                else "OLED DESK · TAP TO ADVANCE",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8C7D6F),
            )
            IconButton(onClick = { onSpeak(word) }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak", tint = accent)
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (sleepExpired) "Gute Nacht" else word,
                color = accent,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 50.sp,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                if (sleepExpired) "Sleep timer paused cards gently"
                else if (showMeaning) meaning
                else "Tap anywhere to reveal",
                color = if (showMeaning && !sleepExpired) Color(0xFFE6DDD2) else Color(0xFF5D534A),
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(0 to "No timer", 10 to "10m sleep", 20 to "20m sleep").forEach { (mins, lbl) ->
                FilterChip(
                    selected = sleepMinutes == mins,
                    onClick = { sleepMinutes = mins },
                    label = { Text(lbl, color = Color(0xFFD6CBBF)) },
                    shape = RoundedCornerShape(50),
                )
            }
        }
    }
}
