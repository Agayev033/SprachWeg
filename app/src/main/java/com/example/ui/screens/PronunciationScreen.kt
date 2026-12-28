package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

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

private fun writeWavFile(target: File, pcmBytes: ByteArray, sampleRate: Int = 16000) {
    val channels = 1
    val bitsPerSample = 16
    val byteRate = sampleRate * channels * bitsPerSample / 8
    val blockAlign = channels * bitsPerSample / 8
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray(Charsets.US_ASCII))
        putInt(36 + pcmBytes.size)
        put("WAVE".toByteArray(Charsets.US_ASCII))
        put("fmt ".toByteArray(Charsets.US_ASCII))
        putInt(16)
        putShort(1.toShort())
        putShort(channels.toShort())
        putInt(sampleRate)
        putInt(byteRate)
        putShort(blockAlign.toShort())
        putShort(bitsPerSample.toShort())
        put("data".toByteArray(Charsets.US_ASCII))
        putInt(pcmBytes.size)
    }.array()
    FileOutputStream(target).use { out ->
        out.write(header)
        out.write(pcmBytes)
    }
}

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
    val scope = rememberCoroutineScope()

    var selectedDrill by remember { mutableStateOf(pronDrills.first()) }
    var manualTranscript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isShadowRecording by remember { mutableStateOf(false) }
    var isPlayingShadow by remember { mutableStateOf(false) }
    var shadowWavFile by remember { mutableStateOf<File?>(null) }
    var recognizerError by remember { mutableStateOf<String?>(null) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf("stt") }
    val waveform = remember { mutableStateListOf<Float>() }
    var recordingJob by remember { mutableStateOf<Job?>(null) }
    var activeAudioRecord by remember { mutableStateOf<AudioRecord?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    fun stopShadowRecording() {
        isShadowRecording = false
        runCatching { activeAudioRecord?.stop() }
        runCatching { activeAudioRecord?.release() }
        activeAudioRecord = null
        recordingJob?.cancel()
        recordingJob = null
    }

    fun stopShadowPlayback() {
        runCatching { activePlayer?.stop() }
        runCatching { activePlayer?.release() }
        activePlayer = null
        isPlayingShadow = false
    }

    DisposableEffect(Unit) {
        onDispose {
            stopShadowRecording()
            stopShadowPlayback()
            speechRecognizer?.destroy()
        }
    }

    @SuppressLint("MissingPermission")
    fun startShadowRecording() {
        stopShadowPlayback()
        stopShadowRecording()
        recognizerError = null
        waveform.clear()
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        }.getOrNull()
        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recognizerError = "Microphone recorder is unavailable right now."
            runCatching { recorder?.release() }
            return
        }
        activeAudioRecord = recorder
        isShadowRecording = true
        recordingJob = scope.launch(Dispatchers.IO) {
            val pcmOut = ByteArrayOutputStream()
            val buf = ShortArray(minBuf / 2)
            try {
                recorder.startRecording()
                while (isActive && isShadowRecording) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        var peak = 0
                        val byteChunk = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until read) {
                            val s = buf[i]
                            byteChunk.putShort(s)
                            val a = abs(s.toInt())
                            if (a > peak) peak = a
                        }
                        pcmOut.write(byteChunk.array())
                        val norm = (peak / 20000f).coerceIn(0.05f, 1f)
                        withContext(Dispatchers.Main) {
                            if (waveform.size >= 44) waveform.removeAt(0)
                            waveform.add(norm)
                        }
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                val bytes = pcmOut.toByteArray()
                if (bytes.isNotEmpty()) {
                    val out = File(context.cacheDir, "shadow_compare.wav")
                    runCatching { writeWavFile(out, bytes, sampleRate) }.onSuccess {
                        withContext(Dispatchers.Main) {
                            shadowWavFile = out
                            isShadowRecording = false
                            activeAudioRecord = null
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        isShadowRecording = false
                        activeAudioRecord = null
                    }
                }
            }
        }
    }

    fun playShadowRecording() {
        val file = shadowWavFile ?: return
        if (!file.exists()) return
        stopShadowPlayback()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    isPlayingShadow = false
                    runCatching { release() }
                    activePlayer = null
                }
                prepare()
                start()
            }
            activePlayer = player
            isPlayingShadow = true
        }.onFailure {
            isPlayingShadow = false
            recognizerError = "Could not play recorded clip."
        }
    }

    fun startGermanListening() {
        val sr = speechRecognizer ?: run {
            recognizerError = "Android SpeechRecognizer is unavailable on this device. You can still use Record & Compare or type below."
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
            if (pendingAction == "shadow") startShadowRecording() else startGermanListening()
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
            subtitle = "Listen → Shadow & Compare → Check sounds",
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

                        // Record & Compare Shadowing Waveform Panel
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(com.example.core.tr("Record & Compare (Shadowing)"), style = MaterialTheme.typography.titleSmall)
                                }
                                val barColor = if (isShadowRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                val trackColor = MaterialTheme.colorScheme.outlineVariant
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surface),
                                ) {
                                    val count = 44
                                    val gap = 4.dp.toPx()
                                    val barW = ((size.width - gap * (count + 1)) / count).coerceAtLeast(2f)
                                    val midY = size.height / 2f
                                    for (i in 0 until count) {
                                        val amp = waveform.getOrNull(i) ?: 0.08f
                                        val h = (amp * size.height * 0.85f).coerceAtLeast(4f)
                                        val x = gap + i * (barW + gap)
                                        drawRoundRect(
                                            color = if (i < waveform.size) barColor else trackColor.copy(alpha = 0.45f),
                                            topLeft = Offset(x, midY - h / 2f),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(4f, 4f),
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isShadowRecording) {
                                                stopShadowRecording()
                                            } else {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context, Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (hasPerm) {
                                                    startShadowRecording()
                                                } else {
                                                    pendingAction = "shadow"
                                                    showPermissionDialog = true
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("shadow_record_btn"),
                                    ) {
                                        Icon(
                                            if (isShadowRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(com.example.core.tr(if (isShadowRecording) "Stop" else "Record clip"))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (isPlayingShadow) stopShadowPlayback() else playShadowRecording()
                                        },
                                        enabled = shadowWavFile?.exists() == true && !isShadowRecording,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("shadow_playback_btn"),
                                    ) {
                                        Icon(
                                            if (isPlayingShadow) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(com.example.core.tr(if (isPlayingShadow) "Stop" else "Play mine"))
                                    }
                                }
                            }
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
                                        pendingAction = "stt"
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
                            label = { Text(com.example.core.tr("Recognized / self-check text")) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = { onEvaluate(selectedDrill.phrase, manualTranscript) }) {
                            Text(com.example.core.tr("Analyze text alignment & phonetic tips"))
                        }
                    }
                }
            }

            if (report != null) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(com.example.core.tr("Evaluation breakdown"), style = MaterialTheme.typography.titleLarge)
                            ScoreBar("Word recognition (STT)", report.wordRecognitionPercent)
                            ScoreBar("Character alignment", report.charAlignmentPercent)
                            Text(com.example.core.trf("Captured: \"{1}\"", report.recognizedText), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
