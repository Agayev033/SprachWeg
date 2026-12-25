package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.LocalAppStrings
import com.example.data.preferences.UserSettings
import com.example.domain.pronunciation.PronunciationReport
import com.example.ui.components.AudioChipButton
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class DrillItem(val tag: String, val phrase: String, val ipa: String, val focus: String)

private val pronDrills = listOf(
    DrillItem("Ä / Ö / Ü", "Die Äpfel öffnen und üben", "/diː ˈɛpfl̩ ˈœfnən ʊnt ˈyːbn̩/", "Rounded umlauts"),
    DrillItem("ß / SS", "Die Straße ist groß", "/diː ˈʃtʁaːsə ɪst ɡʁoːs/", "Long vowel + sharp Eszett"),
    DrillItem("CH", "Ich spreche Deutsch im Buchladen", "/ɪç ˈʃpʁɛçə dɔɪtʃ/", "Front ich-Laut vs back ach-Laut"),
    DrillItem("SCH", "Die Schule und die Schwester", "/diː ˈʃuːlə ʊnt diː ˈʃvɛstɐ/", "Smooth SCH cluster"),
    DrillItem("W vs V", "Der Vater trinkt kaltes Wasser", "/deːɐ̯ ˈfaːtɐ tʁɪŋkt ˈkaltəs ˈvasɐ/", "V=/f/ vs W=/v/"),
    DrillItem("Z / TS", "Die Zeit am Zug ist wichtig", "/diː tsaɪt am tsuːk/", "Sharp /ts/ onset"),
    DrillItem("EI vs IE", "Sie schreibt einen langen Brief", "/ziː ʃʁaɪpt ˈaɪnən ˈlaŋən bʁiːf/", "ei=/aɪ/ vs ie=/iː/"),
    DrillItem("R", "Mein Bruder reist nach Berlin", "/maɪn ˈbʁuːdɐ ʁaɪst naːx bɛʁˈliːn/", "Uvular R & vocalized -er"),
)

@Composable
fun PronunciationScreen(
    settings: UserSettings,
    report: PronunciationReport?,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onEvaluate: (String, String) -> Unit,
    onClearReport: () -> Unit,
    onMicPrivacyAccepted: () -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedDrill by remember { mutableStateOf(pronDrills.first()) }
    var manualTranscript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var recognizerError by remember { mutableStateOf<String?>(null) }
    var showPermissionDialog by remember { mutableStateOf(false) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(Unit) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun startGermanListening() {
        val sr = speechRecognizer ?: run {
            recognizerError = "Android SpeechRecognizer is unavailable on this device. You can type what you practiced below to inspect sound tips."
            return
        }
        recognizerError = null
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                recognizerError = "Speech capture ended (code $error). Try again in a quiet room or type manually."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) {
                    manualTranscript = text
                    onEvaluate(selectedDrill.phrase, text)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.germanRegionTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, selectedDrill.phrase)
        }
        sr.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onMicPrivacyAccepted()
            startGermanListening()
        } else {
            recognizerError = "Microphone permission was denied. You can still listen to reference audio and use manual analysis."
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text(strings.micPermissionTitle) },
            text = { Text(strings.micPermissionBody) },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionDialog = false
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text(strings.grantPermission) }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) { Text(strings.cancelLabel) }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.pronunciationTitle,
            subtitle = "Listen → Record → Compare sounds",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                        Text(
                            strings.pronunciationDisclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pronDrills.forEach { drill ->
                        FilterChip(
                            selected = selectedDrill.tag == drill.tag,
                            onClick = {
                                selectedDrill = drill
                                onClearReport()
                                manualTranscript = ""
                                recognizerError = null
                            },
                            label = { Text(drill.tag) },
                        )
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(selectedDrill.focus, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(selectedDrill.phrase, style = MaterialTheme.typography.displayMedium)
                        Text(selectedDrill.ipa, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AudioChipButton(strings.playAudio, onClick = { onSpeak(selectedDrill.phrase, 1.0f) })
                            AudioChipButton("Slow 0.65x", onClick = { onSpeak(selectedDrill.phrase, 0.65f) })
                        }
                        Button(
                            onClick = {
                                if (isListening) {
                                    speechRecognizer?.stopListening()
                                    isListening = false
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        startGermanListening()
                                    } else {
                                        showPermissionDialog = true
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pronunciation_record_btn"),
                        ) {
                            Icon(if (isListening) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isListening) strings.listeningNow else strings.recordVoice)
                        }
                        recognizerError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        OutlinedTextField(
                            value = manualTranscript,
                            onValueChange = { manualTranscript = it },
                            label = { Text("Recognized / self-check text") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = { onEvaluate(selectedDrill.phrase, manualTranscript) }) {
                            Text("Analyze text alignment & phonetic tips")
                        }
                    }
                }
            }

            if (report != null) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Evaluation breakdown", style = MaterialTheme.typography.titleLarge)
                            ScoreBar("Word recognition (STT)", report.wordRecognitionPercent)
                            ScoreBar("Character alignment", report.charAlignmentPercent)
                            Text("Captured: \"${report.recognizedText}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (report.focusSoundsDetected.isNotEmpty()) {
                                Text("Focus sounds: ${report.focusSoundsDetected.joinToString(" · ")}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            report.tips.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(report.assessmentNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ScoreBar(label: String, percent: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$percent%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
        )
    }
}
