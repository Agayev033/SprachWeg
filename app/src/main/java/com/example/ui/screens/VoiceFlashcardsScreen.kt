package com.example.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

@Composable
fun VoiceFlashcardsScreen(
    vocab: List<VocabEntry>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    var idx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var lastHeard by remember { mutableStateOf("Say: 'zeigen', 'nochmal', 'gut', or 'leicht'") }
    var reviewed by remember { mutableIntStateOf(0) }

    val card = vocab.getOrNull(idx % vocab.size.coerceAtLeast(1))
    val word = card?.let { "${it.article} ${it.german}".trim() } ?: "das Buch"
    val meaning = card?.meaningEn ?: "book"

    fun advance(xp: Int) {
        reviewed += 1
        LearnerGamificationStore.awardActivityXp(gPrefs, xp, "q_review", 1)
        revealed = false
        idx += 1
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val heard = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.lowercase().orEmpty()
        if (heard.isNotBlank()) {
            lastHeard = "Heard: \"$heard\""
            when {
                heard.contains("zeig") || heard.contains("show") -> { revealed = true; onSpeak(word) }
                heard.contains("nochmal") || heard.contains("again") -> advance(2)
                heard.contains("gut") || heard.contains("good") -> advance(8)
                heard.contains("leicht") || heard.contains("easy") -> advance(12)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Voice Flashcards", "Hands-free commands · $reviewed reviewed", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(word, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    IconButton(onClick = { onSpeak(word) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear word")
                    }
                    if (revealed) Text(meaning, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Text(lastHeard, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Button(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE")
                    }
                    runCatching { micLauncher.launch(intent) }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("voice_cards_mic_btn"),
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(com.example.core.tr("Listen for Command"))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { revealed = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(com.example.core.tr("Show")) }
                OutlinedButton(onClick = { advance(2) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(com.example.core.tr("Again")) }
                Button(onClick = { advance(8) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(com.example.core.tr("Good")) }
            }
        }
    }
}
