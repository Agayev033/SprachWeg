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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.data.ai.DeterministicGermanChecker
import com.example.data.exams.ListeningSpeakingTestBank
import com.example.data.preferences.UserSettings
import com.example.domain.pronunciation.PronunciationAnalyzer
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private data class ReadingPrompt(val passageDe: String, val question: String, val options: List<String>, val correctIndex: Int)
private data class WritingPrompt(val promptEn: String, val hintDe: String)

private val readingByLevel = mapOf(
    "A0" to ReadingPrompt("Ich heiße Lukas. Ich trinke morgens gern Tee und esse Brot mit Käse.", "What does Lukas drink in the morning?", listOf("Coffee", "Tea", "Milk", "Juice"), 1),
    "A1" to ReadingPrompt("Am Samstag fährt Sofia mit dem Zug nach Hamburg. Sie besucht dort ihre Schwester und bleibt zwei Tage.", "How long does Sofia stay in Hamburg?", listOf("One day", "Two days", "One week", "Three days"), 1),
    "A2" to ReadingPrompt("Da es heute stark regnet, nehmen wir nicht das Fahrrad, sondern fahren mit der U-Bahn ins Büro.", "Why do they take the subway?", listOf("The bike is broken", "Heavy rain", "The office moved", "No bus exists"), 1),
    "B1" to ReadingPrompt("Viele Studierende arbeiten neben dem Studium in Teilzeit, um praktische Erfahrungen zu sammeln und ihre Miete zu finanzieren.", "Why do many students work part-time?", listOf("Only for fun", "Experience and rent", "Required by law", "To skip exams"), 1),
    "B2" to ReadingPrompt("Obwohl digitale Lehrmittel den Zugang zu Wissen erleichtern, betonen Pädagogen, dass der persönliche Austausch im Seminarraum unersetzlich bleibt.", "What do educators emphasize?", listOf("Digital tools replace teachers", "In-person exchange stays irreplaceable", "Seminars should stop", "Books are obsolete"), 1),
    "C1" to ReadingPrompt("Angesichts des demografischen Wandels stehen Kommunen vor der Herausforderung, Infrastruktur langfristig und generationengerecht umzugestalten.", "What challenge do municipalities face?", listOf("Cutting libraries", "Reshaping infrastructure sustainably", "Shortening school days", "Banning public transit"), 1),
    "C2" to ReadingPrompt("Die Tragfähigkeit einer Theorie erweist sich nicht zuletzt darin, ob sie widersprüchliche Befunde kohärent zu integrieren vermag.", "How is a theory's robustness shown?", listOf("By ignoring contradictions", "By integrating contradictory findings coherently", "By staying vague", "By avoiding revision"), 1),
)

private val writingByLevel = mapOf(
    "A0" to WritingPrompt("Introduce yourself in 1–2 short German sentences (name & city).", "Hallo, ich heiße … Ich wohne in …"),
    "A1" to WritingPrompt("Write about your morning routine (2 sentences).", "Ich stehe um … Uhr auf. Ich trinke …"),
    "A2" to WritingPrompt("Write a short note explaining why you are late to an appointment.", "Es tut mir leid, weil …"),
    "B1" to WritingPrompt("Give your opinion on learning German by reading books (2–3 sentences).", "Meiner Meinung nach hilft das Lesen, weil …"),
    "B2" to WritingPrompt("Compare working from home vs. the office using 'einerseits / andererseits'.", "Einerseits …, andererseits …"),
    "C1" to WritingPrompt("Write a concise argument on lifelong learning in a digital society.", "Es lässt sich festhalten, dass …"),
    "C2" to WritingPrompt("Compose a nuanced thesis on how language shapes perception.", "Insofern Sprache unser Denken …"),
)

@Composable
fun FullCertificateExamScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordAttempt: (String, CefrLevel, String, Int, Int, Int) -> Unit,
    onOpenListeningTest: () -> Unit = {},
    onOpenWriting: () -> Unit = {},
    onOpenReader: () -> Unit = {},
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val support = com.example.core.LocalSupportLanguage.current

    var selectedLevel by remember { mutableStateOf(settings.currentLevel.code) }
    var phase by remember { mutableIntStateOf(0) } // 0=intro, 1=Hören, 2=Lesen, 3=Schreiben, 4=Sprechen, 5=Result
    var secondsLeft by remember { mutableIntStateOf(480) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    val pack = remember(selectedLevel) { ListeningSpeakingTestBank.forLevel(selectedLevel) }
    val listenItem = remember(pack) { pack.listening.first() }
    val speakItem = remember(pack) { pack.speaking.first() }
    val readItem = remember(selectedLevel) { readingByLevel[selectedLevel] ?: readingByLevel.getValue("A1") }
    val writeItem = remember(selectedLevel) { writingByLevel[selectedLevel] ?: writingByLevel.getValue("A1") }

    var listenPick by remember(selectedLevel) { mutableIntStateOf(-1) }
    var readPick by remember(selectedLevel) { mutableIntStateOf(-1) }
    var writtenText by remember(selectedLevel) { mutableStateOf("") }
    var spokenText by remember(selectedLevel) { mutableStateOf("") }
    var isListeningMic by remember { mutableStateOf(false) }
    var micNote by remember { mutableStateOf<String?>(null) }

    var listenPct by remember { mutableIntStateOf(0) }
    var readPct by remember { mutableIntStateOf(0) }
    var writePct by remember { mutableIntStateOf(0) }
    var speakPct by remember { mutableIntStateOf(0) }
    var writeFeedback by remember { mutableStateOf("") }
    var speakFeedback by remember { mutableStateOf("") }
    var savedAttempt by remember { mutableStateOf(false) }

    val sr = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(Unit) { onDispose { sr?.destroy() } }

    fun startMic() {
        val engine = sr ?: run {
            micNote = "Speech recognizer unavailable. Type what you spoke below."
            return
        }
        micNote = null
        engine.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListeningMic = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListeningMic = false }
            override fun onError(error: Int) { isListeningMic = false; micNote = "Mic ended (code $error). You can retry or type below." }
            override fun onResults(results: Bundle?) {
                isListeningMic = false
                val hit = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (hit.isNotBlank()) spokenText = hit
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (p.isNotBlank()) spokenText = p
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.germanRegionTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        engine.startListening(intent)
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startMic() else micNote = "Microphone permission denied."
    }

    fun finishExam() {
        listenPct = if (listenPick == listenItem.correctIndex) 100 else 0
        readPct = if (readPick == readItem.correctIndex) 100 else 0
        val wEval = DeterministicGermanChecker.evaluate(writtenText, CefrLevel.fromCode(selectedLevel), support)
        writePct = wEval.score
        writeFeedback = wEval.feedback
        val sEval = PronunciationAnalyzer.evaluate(speakItem.targetDe, spokenText)
        speakPct = ((sEval.wordRecognitionPercent + sEval.charAlignmentPercent) / 2).coerceIn(0, 100)
        speakFeedback = sEval.assessmentNote
        val totalPct = (listenPct + readPct + writePct + speakPct) / 4
        if (!savedAttempt) {
            savedAttempt = true
            onRecordAttempt("SprachWeg Cert", CefrLevel.fromCode(selectedLevel), "4-Skill Mock", totalPct, 100, elapsedSec.coerceAtLeast(10))
        }
        phase = 5
    }

    LaunchedEffect(phase) {
        if (phase in 1..4) {
            while (secondsLeft > 0 && phase in 1..4) {
                delay(1000L)
                secondsLeft--
                elapsedSec++
            }
            if (secondsLeft == 0 && phase in 1..4) finishExam()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "4-Skill Certificate Exam",
            subtitle = if (phase in 1..4) {
                "Section $phase/4 · ${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')} left"
            } else "Hören · Lesen · Schreiben · Sprechen",
            onBack = onBack,
            trailing = {
                if (phase in 1..4) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text("${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
        )

        if (phase in 1..4) {
            LinearProgressIndicator(progress = { phase / 4f }, modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (phase) {
                0 -> {
                    item {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(com.example.core.tr("Timed Full Simulation (8 min)"), style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    com.example.core.tr("Complete all four CEFR exam sections (25% weight each): Hören, Lesen, Schreiben, and Sprechen. Passing threshold: 60%."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ListeningSpeakingTestBank.allLevels.forEach { lvl ->
                                        FilterChip(selected = selectedLevel == lvl, onClick = { selectedLevel = lvl }, label = { Text(lvl) })
                                    }
                                }
                                Button(
                                    onClick = {
                                        listenPick = -1; readPick = -1; writtenText = ""; spokenText = ""
                                        secondsLeft = 480; elapsedSec = 0; savedAttempt = false
                                        phase = 1
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cert_exam_start_btn"),
                                ) { Text(com.example.core.trf("Start {1} Mock Exam", selectedLevel)) }
                            }
                        }
                    }
                }
                1 -> item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(selectedLevel)
                                Text(com.example.core.tr("1 · Hören (Listening — 25%)"), style = MaterialTheme.typography.titleMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onSpeak(listenItem.audioDe, 0.95f) }, modifier = Modifier.height(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(com.example.core.tr("Play Audio"))
                                }
                                OutlinedButton(onClick = { onSpeak(listenItem.audioDe, 0.72f) }, modifier = Modifier.height(48.dp)) {
                                    Text(com.example.core.tr("Slow 0.7x"))
                                }
                            }
                            Text(listenItem.questionEn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            listenItem.options.forEachIndexed { idx, opt ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (listenPick == idx) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    onClick = { listenPick = idx },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(opt, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Button(onClick = { phase = 2 }, enabled = listenPick >= 0, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(com.example.core.tr("Next: Lesen →"))
                            }
                        }
                    }
                }
                2 -> item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(selectedLevel)
                                Text(com.example.core.tr("2 · Lesen (Reading — 25%)"), style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(readItem.passageDe, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(readItem.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            readItem.options.forEachIndexed { idx, opt ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (readPick == idx) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    onClick = { readPick = idx },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(opt, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Button(onClick = { phase = 3 }, enabled = readPick >= 0, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(com.example.core.tr("Next: Schreiben →"))
                            }
                        }
                    }
                }
                3 -> item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(selectedLevel)
                                Text(com.example.core.tr("3 · Schreiben (Writing — 25%)"), style = MaterialTheme.typography.titleMedium)
                            }
                            Text(writeItem.promptEn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(com.example.core.trf("Starter: {1}", writeItem.hintDe), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(
                                value = writtenText,
                                onValueChange = { writtenText = it },
                                minLines = 4,
                                label = { Text(com.example.core.tr("Your German response")) },
                                modifier = Modifier.fillMaxWidth().testTag("cert_writing_input"),
                            )
                            Button(onClick = { phase = 4 }, enabled = writtenText.isNotBlank(), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(com.example.core.tr("Next: Sprechen →"))
                            }
                        }
                    }
                }
                4 -> item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(selectedLevel)
                                Text(com.example.core.tr("4 · Sprechen (Speaking — 25%)"), style = MaterialTheme.typography.titleMedium)
                            }
                            Text(speakItem.promptEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(speakItem.targetDe, style = MaterialTheme.typography.titleMedium)
                                    Text(com.example.core.trf("Tip: {1}", speakItem.focusTip), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSpeak(speakItem.targetDe, 0.9f) }, modifier = Modifier.height(48.dp)) {
                                    Text(com.example.core.tr("Hear Model"))
                                }
                                Button(
                                    onClick = {
                                        if (isListeningMic) { sr?.stopListening(); isListeningMic = false }
                                        else {
                                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (ok) startMic() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(if (isListeningMic) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(com.example.core.tr(if (isListeningMic) "Stop" else "Record"))
                                }
                            }
                            micNote?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                            OutlinedTextField(
                                value = spokenText,
                                onValueChange = { spokenText = it },
                                label = { Text(com.example.core.tr("Recognized / spoken German")) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                            )
                            Button(onClick = { finishExam() }, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cert_finish_btn")) {
                                Text(com.example.core.tr("Finish & Score Certificate"))
                            }
                        }
                    }
                }
                else -> {
                    val total = (listenPct + readPct + writePct + speakPct) / 4
                    val passed = total >= 60
                    item {
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (passed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        if (passed) Icons.Filled.CheckCircle else Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Column {
                                        Text(
                                            if (passed) "Certificate Passed — $selectedLevel" else "Keep Practicing — $selectedLevel",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(com.example.core.trf("Overall score: {1}% · Saved to Profile", total), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                listOf(
                                    "Hören (Listening)" to listenPct,
                                    "Lesen (Reading)" to readPct,
                                    "Schreiben (Writing)" to writePct,
                                    "Sprechen (Speaking)" to speakPct,
                                ).forEach { (label, pct) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(label, style = MaterialTheme.typography.bodySmall)
                                            Text("$pct%", style = MaterialTheme.typography.labelLarge, color = if (pct >= 60) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                        }
                                        LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                                Text(com.example.core.trf("Writing note: {1}", writeFeedback), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(com.example.core.trf("Speaking note: {1}", speakFeedback), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(com.example.core.tr("Recommended Next Steps"), style = MaterialTheme.typography.titleMedium)
                                if (listenPct < 60 || speakPct < 60) {
                                    OutlinedButton(onClick = onOpenListeningTest, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                        Text(com.example.core.tr("Practice Listening & Speaking Test"))
                                    }
                                }
                                if (readPct < 60) {
                                    OutlinedButton(onClick = onOpenReader, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                        Text(com.example.core.trf("Read Tiered {1} Books", selectedLevel))
                                    }
                                }
                                if (writePct < 60) {
                                    OutlinedButton(onClick = onOpenWriting, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                        Text(com.example.core.tr("Open Writing Center"))
                                    }
                                }
                                Button(onClick = { phase = 0 }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                    Text(com.example.core.tr("Take Another Level Exam"))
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
