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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.exams.ListeningSpeakingTestBank
import com.example.data.preferences.UserSettings
import com.example.domain.pronunciation.PronunciationAnalyzer
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlin.math.roundToInt

private enum class TestPhase { INTRO, LISTENING, SPEAKING, RESULTS }

@Composable
fun ListeningSpeakingTestScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordAttempt: (board: String, level: String, skill: String, score: Int, total: Int, durationSec: Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val supportLang = settings.supportLanguage

    var selectedLevel by remember { mutableStateOf(settings.currentLevel.code) }
    val pack = remember(selectedLevel) { ListeningSpeakingTestBank.forLevel(selectedLevel) }

    var phase by remember { mutableStateOf(TestPhase.INTRO) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var speed by remember { mutableStateOf(1.0f) }
    var startTimeMs by remember { mutableLongStateOf(0L) }
    var attemptRecorded by remember { mutableStateOf(false) }

    val selectedMcq = remember(selectedLevel) { mutableStateMapOf<String, Int>() }
    val dictationInputs = remember(selectedLevel) { mutableStateMapOf<String, String>() }
    val playCounts = remember(selectedLevel) { mutableStateMapOf<String, Int>() }
    val speakingInputs = remember(selectedLevel) { mutableStateMapOf<String, String>() }
    val speakingScores = remember(selectedLevel) { mutableStateMapOf<String, Int>() }
    val speakingFeedback = remember(selectedLevel) { mutableStateMapOf<String, String>() }

    var isListeningMic by remember { mutableStateOf(false) }
    var micMessage by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(Unit) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun startVoiceCapture(targetPromptDe: String, itemId: String) {
        val sr = speechRecognizer ?: run {
            micMessage = pickLocalized(
                supportLang,
                "Speech recognition unavailable on this device. Type what you said below to score.",
                "Bu cihazda səs tanıma mövcud deyil. Aşağıda dediyinizi yazaraq qiymətləndirin.",
                "Bu cihazda ses tanıma kullanılamıyor. Puanlamak için aşağıya yazdığınız metni girin.",
            )
            return
        }
        micMessage = null
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListeningMic = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListeningMic = false }
            override fun onError(error: Int) {
                isListeningMic = false
                micMessage = "Mic capture ended (code $error). Try again or type below."
            }
            override fun onResults(results: Bundle?) {
                isListeningMic = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    speakingInputs[itemId] = spoken
                    val report = PronunciationAnalyzer.evaluate(targetPromptDe, spoken)
                    speakingScores[itemId] = report.wordRecognitionPercent
                    speakingFeedback[itemId] = if (report.focusSoundsDetected.isNotEmpty()) {
                        "${report.wordRecognitionPercent}% match · Focus: ${report.focusSoundsDetected.joinToString(", ")}"
                    } else {
                        "${report.wordRecognitionPercent}% word match"
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.germanRegionTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, targetPromptDe)
        }
        sr.startListening(intent)
    }

    var pendingSpeakingId by remember { mutableStateOf("") }
    var pendingSpeakingTarget by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startVoiceCapture(pendingSpeakingTarget, pendingSpeakingId)
        } else {
            micMessage = pickLocalized(
                supportLang,
                "Microphone permission denied. You can still type your response to score it.",
                "Mikrofon icazəsi verilmədi. Cavabınızı yazaraq qiymətləndirə bilərsiniz.",
                "Mikrofon izni reddedildi. Yanıtınızı yazarak puanlayabilirsiniz.",
            )
        }
    }

    fun resetTest(newLevel: String = selectedLevel) {
        selectedLevel = newLevel
        phase = TestPhase.INTRO
        currentIndex = 0
        attemptRecorded = false
        micMessage = null
        isListeningMic = false
        selectedMcq.clear()
        dictationInputs.clear()
        playCounts.clear()
        speakingInputs.clear()
        speakingScores.clear()
        speakingFeedback.clear()
    }

    fun computeListeningPercent(): Int {
        if (pack.listening.isEmpty()) return 0
        var pts = 0
        val maxPts = pack.listening.size * 100
        pack.listening.forEach { item ->
            val mcqOk = selectedMcq[item.id] == item.correctIndex
            val dict = dictationInputs[item.id].orEmpty().trim()
            val bonusOk = dict.isNotBlank() && dict.contains(item.dictationKeyword, ignoreCase = true)
            pts += if (dict.isBlank()) {
                if (mcqOk) 100 else 0
            } else {
                (if (mcqOk) 80 else 0) + (if (bonusOk) 20 else 0)
            }
        }
        return (pts.toFloat() / maxPts * 100f).roundToInt().coerceIn(0, 100)
    }

    fun computeSpeakingPercent(): Int {
        if (pack.speaking.isEmpty()) return 0
        val sum = pack.speaking.sumOf { speakingScores[it.id] ?: 0 }
        return (sum.toFloat() / pack.speaking.size).roundToInt().coerceIn(0, 100)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = pickLocalized(supportLang, "Listening & Speaking Test", "Dinləmə və Danışıq Testi", "Dinleme ve Konuşma Testi"),
            subtitle = "$selectedLevel · Hören & Sprechen",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (phase == TestPhase.INTRO) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Hearing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    pickLocalized(supportLang, "2-Part Proficiency Check", "2 hissəli bacarıq yoxlaması", "2 Bölümlü Yeterlilik Testi"),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                pickLocalized(
                                    supportLang,
                                    "Part 1: Listen to 3 German prompts (adjustable speed 0.75x / 1.0x / 1.2x), answer comprehension questions, and optionally type a key word.\nPart 2: Speak 3 target sentences aloud using the microphone (or type a self-check).",
                                    "Hissə 1: 3 alman səsli tapşırığı dinləyin, suallara cavab verin və istəsəniz açar sözü yazın.\nHissə 2: 3 hədəf cümləni mikrofonla səsləndirin (və ya özünüzü yoxlamaq üçün yazın).",
                                    "Bölüm 1: 3 Almanca sesli soruyu dinleyin, anlama sorularını yanıtlayın ve isteğe bağlı anahtar kelime yazın.\nBölüm 2: 3 hedef cümleyi mikrofonla seslendirin (veya yazarak kontrol edin).",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    Text(
                        pickLocalized(supportLang, "Select CEFR Level (A0–C2)", "CEFR səviyyəsini seçin (A0–C2)", "CEFR Seviyesi Seçin (A0–C2)"),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ListeningSpeakingTestBank.allLevels.forEach { lvl ->
                            FilterChip(
                                selected = selectedLevel == lvl,
                                onClick = { selectedLevel = lvl },
                                label = { Text(lvl) },
                                modifier = Modifier.testTag("ls_level_chip_$lvl"),
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            startTimeMs = System.currentTimeMillis()
                            currentIndex = 0
                            attemptRecorded = false
                            phase = TestPhase.LISTENING
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("ls_start_test_btn"),
                    ) {
                        Text(
                            pickLocalized(
                                supportLang,
                                "Start $selectedLevel Test (6 tasks)",
                                "$selectedLevel testinə başla (6 tapşırıq)",
                                "$selectedLevel Testini Başlat (6 görev)",
                            )
                        )
                    }
                }
            } else if (phase == TestPhase.LISTENING) {
                val item = pack.listening[currentIndex]
                val overallStep = currentIndex + 1
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CefrBadge(selectedLevel)
                                Text(
                                    pickLocalized(supportLang, "Part 1 · Listening", "Hissə 1 · Dinləmə", "Bölüm 1 · Dinleme"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text("$overallStep / 6", style = MaterialTheme.typography.labelLarge)
                        }
                        LinearProgressIndicator(
                            progress = { overallStep / 6f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        )
                    }
                }

                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(item.titleEn, style = MaterialTheme.typography.titleLarge)
                            Text(
                                pickLocalized(supportLang, item.questionEn, item.questionAz, item.questionTr),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        playCounts[item.id] = (playCounts[item.id] ?: 0) + 1
                                        onSpeak(item.audioDe, speed)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp).testTag("ls_play_audio_btn"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(pickLocalized(supportLang, "Play Audio", "Səsi oxut", "Sesi Oynat"))
                                }
                                Text(
                                    com.example.core.trf("Played {1}x", playCounts[item.id] ?: 0),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.2f to "1.2x").forEach { (spd, lbl) ->
                                    FilterChip(
                                        selected = speed == spd,
                                        onClick = { speed = spd },
                                        label = { Text(lbl) },
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.options.forEachIndexed { idx, opt ->
                            val isSelected = selectedMcq[item.id] == idx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                onClick = { selectedMcq[item.id] = idx },
                                modifier = Modifier.fillMaxWidth().testTag("ls_option_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        ('A' + idx).toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                    )
                                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    if (isSelected) Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = dictationInputs[item.id].orEmpty(),
                        onValueChange = { dictationInputs[item.id] = it },
                        label = {
                            Text(pickLocalized(supportLang, "Optional bonus: write one key German word you heard", "Əlavə: eşitdiyiniz açar sözü yazın", "İsteğe bağlı: duyduğunuz bir anahtar kelime yazın"))
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ls_dictation_input"),
                    )
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (currentIndex > 0) {
                            OutlinedButton(
                                onClick = { currentIndex-- },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text(pickLocalized(supportLang, "Previous", "Əvvəlki", "Önceki")) }
                        }
                        Button(
                            onClick = {
                                if (currentIndex < pack.listening.lastIndex) {
                                    currentIndex++
                                } else {
                                    currentIndex = 0
                                    phase = TestPhase.SPEAKING
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("ls_next_btn"),
                        ) {
                            Text(
                                com.example.core.tr(if (currentIndex < pack.listening.lastIndex) {
                                    pickLocalized(supportLang, "Next Listening", "Növbəti", "Sonraki")
                                } else {
                                    pickLocalized(supportLang, "Start Speaking →", "Danışığa keç →", "Konuşmaya Geç →")
                                }
                            ))
                        }
                    }
                }
            } else if (phase == TestPhase.SPEAKING) {
                val item = pack.speaking[currentIndex]
                val overallStep = pack.listening.size + currentIndex + 1
                val typedText = speakingInputs[item.id].orEmpty()
                val itemScore = speakingScores[item.id]

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CefrBadge(selectedLevel)
                                Text(
                                    pickLocalized(supportLang, "Part 2 · Speaking", "Hissə 2 · Danışıq", "Bölüm 2 · Konuşma"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Text("$overallStep / 6", style = MaterialTheme.typography.labelLarge)
                        }
                        LinearProgressIndicator(
                            progress = { overallStep / 6f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        )
                    }
                }

                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                pickLocalized(supportLang, item.promptEn, item.promptAz, item.promptTr),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(item.targetDe, style = MaterialTheme.typography.headlineSmall)
                            Text(com.example.core.trf("Tip: {1}", item.focusTip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSpeak(item.targetDe, 0.85f) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(pickLocalized(supportLang, "Hear Model", "Nümunəni dinlə", "Örneği Dinle"))
                                }
                                Button(
                                    onClick = {
                                        if (isListeningMic) {
                                            speechRecognizer?.stopListening()
                                            isListeningMic = false
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                startVoiceCapture(item.targetDe, item.id)
                                            } else {
                                                pendingSpeakingId = item.id
                                                pendingSpeakingTarget = item.targetDe
                                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    modifier = Modifier.height(48.dp).testTag("ls_record_speaking_btn"),
                                ) {
                                    Icon(if (isListeningMic) Icons.Filled.MicOff else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(com.example.core.tr(if (isListeningMic) "Listening…" else pickLocalized(supportLang, "Speak Now", "Danış", "Konuş")))
                                }
                            }
                            if (micMessage != null) {
                                Text(micMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = typedText,
                        onValueChange = { speakingInputs[item.id] = it },
                        label = {
                            Text(pickLocalized(supportLang, "Transcript / self-check sentence", "Transkript / özünü yoxlama cümləsi", "Transkript / kontrol cümlesi"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ls_speaking_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (typedText.isNotBlank()) {
                                val report = PronunciationAnalyzer.evaluate(item.targetDe, typedText)
                                speakingScores[item.id] = report.wordRecognitionPercent
                                speakingFeedback[item.id] = "${report.wordRecognitionPercent}% word match" +
                                    if (report.focusSoundsDetected.isNotEmpty()) " · Focus: ${report.focusSoundsDetected.joinToString(", ")}" else ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ls_score_speaking_btn"),
                    ) {
                        Text(pickLocalized(supportLang, "Score My Response", "Cavabımı qiymətləndir", "Yanıtımı Puanla"))
                    }
                }

                if (itemScore != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(com.example.core.trf("Speaking Score: {1}%", itemScore), style = MaterialTheme.typography.titleMedium)
                                Text(speakingFeedback[item.id].orEmpty(), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (currentIndex > 0) currentIndex-- else {
                                    currentIndex = pack.listening.lastIndex
                                    phase = TestPhase.LISTENING
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(pickLocalized(supportLang, "Back", "Geri", "Geri")) }
                        Button(
                            onClick = {
                                if (currentIndex < pack.speaking.lastIndex) {
                                    currentIndex++
                                } else {
                                    val listenPct = computeListeningPercent()
                                    val speakPct = computeSpeakingPercent()
                                    val totalPct = ((listenPct + speakPct) / 2f).roundToInt()
                                    if (!attemptRecorded) {
                                        attemptRecorded = true
                                        val elapsed = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
                                        onRecordAttempt("SprachWeg", selectedLevel, "Hören & Sprechen", totalPct, 100, elapsed)
                                    }
                                    phase = TestPhase.RESULTS
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("ls_finish_btn"),
                        ) {
                            Text(
                                com.example.core.tr(if (currentIndex < pack.speaking.lastIndex) {
                                    pickLocalized(supportLang, "Next Speaking", "Növbəti", "Sonraki")
                                } else {
                                    pickLocalized(supportLang, "See Results", "Nəticəyə bax", "Sonuçları Gör")
                                }
                            ))
                        }
                    }
                }
            } else {
                val listenPct = computeListeningPercent()
                val speakPct = computeSpeakingPercent()
                val totalPct = ((listenPct + speakPct) / 2f).roundToInt()
                val passed = totalPct >= 65

                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("$totalPct%", style = MaterialTheme.typography.displayMedium, color = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (passed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        if (passed) "Ready for $selectedLevel" else "Keep practicing $selectedLevel",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(com.example.core.trf("Listening (Hören): {1}%", listenPct), style = MaterialTheme.typography.bodyMedium)
                                LinearProgressIndicator(progress = { listenPct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(com.example.core.trf("Speaking (Sprechen): {1}%", speakPct), style = MaterialTheme.typography.bodyMedium)
                                LinearProgressIndicator(progress = { speakPct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                            }
                            Text(
                                com.example.core.tr("Saved to your Exam & Progress history."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    Text(pickLocalized(supportLang, "Review & Transcripts", "Təhlil və mətnlər", "İnceleme ve Transkriptler"), style = MaterialTheme.typography.titleMedium)
                }

                pack.listening.forEach { li ->
                    val ok = selectedMcq[li.id] == li.correctIndex
                    item(key = "res_${li.id}") {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(com.example.core.trf("Listening · {1}", li.titleEn), style = MaterialTheme.typography.labelLarge)
                                    Text(if (ok) "✓ Correct" else "✗ Review", color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                                }
                                Text(li.audioDe, style = MaterialTheme.typography.bodySmall)
                                Text(com.example.core.trf("Answer: {1}", li.options[li.correctIndex]), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                pack.speaking.forEach { si ->
                    val sc = speakingScores[si.id] ?: 0
                    item(key = "res_${si.id}") {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(com.example.core.tr("Speaking"), style = MaterialTheme.typography.labelLarge)
                                    Text("$sc%", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                                }
                                Text(si.targetDe, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                if (!speakingInputs[si.id].isNullOrBlank()) {
                                    Text(com.example.core.trf("You: {1}", speakingInputs[si.id]), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { resetTest(selectedLevel) }, modifier = Modifier.weight(1f).height(48.dp).testTag("ls_retry_btn")) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(pickLocalized(supportLang, "Retry", "Təkrarla", "Tekrarla"))
                        }
                        Button(onClick = onBack, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text(pickLocalized(supportLang, "Done", "Hazırdır", "Bitti"))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
