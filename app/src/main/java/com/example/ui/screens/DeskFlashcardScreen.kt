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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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

    LaunchedEffect(idx) {
        delay(6000)
        showMeaning = true
    }

    val (word, meaning) = if (vocab.isNotEmpty()) {
        val v = vocab[idx % vocab.size]
        "${v.article} ${v.german}".trim() to v.meaningEn
    } else fallback[idx % fallback.size]

    val accent = when {
        word.startsWith("der ") -> Color(0xFF60A5FA)
        word.startsWith("die ") -> Color(0xFFF472B6)
        word.startsWith("das ") -> Color(0xFF34D399)
        else -> Color(0xFFF8FAFC)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable {
                if (!showMeaning) showMeaning = true
                else {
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit desk mode", tint = Color(0xFF94A3B8))
            }
            Text("OLED DESK CARD · TAP TO ADVANCE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
            IconButton(onClick = { onSpeak(word) }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak", tint = accent)
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                word,
                color = accent,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 50.sp,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                if (showMeaning) meaning else "Tap anywhere to reveal",
                color = if (showMeaning) Color(0xFFE2E8F0) else Color(0xFF475569),
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
