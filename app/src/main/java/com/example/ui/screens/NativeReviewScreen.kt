package com.example.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.data.ai.DeterministicGermanChecker
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader
import java.util.Locale

private data class NativeCheckItem(
    val label: String,
    val passed: Boolean,
    val detail: String,
)

private data class NativeSuggestion(
    val original: String,
    val suggested: String,
    val rule: String,
)

private data class NativeReviewReport(
    val fluencyPct: Int,
    val registerPct: Int,
    val checklist: List<NativeCheckItem>,
    val suggestions: List<NativeSuggestion>,
    val summary: String,
    val naturalRewrite: String,
)

private val nativePromptSamples = listOf(
    "A1" to "Ich möchte bitte einen Termin beim Arzt machen.",
    "A2" to "Könnten Sie mir bitte sagen, wo der Bahnhof ist?",
    "B1" to "Ich lerne Deutsch, weil ich in Berlin arbeiten möchte.",
    "B2" to "Meiner Meinung nach sollten wir mehr öffentliche Verkehrsmittel nutzen.",
    "C1" to "Trotz der Herausforderungen bietet dieses Projekt nachhaltige Vorteile.",
    "C2" to "Anbetracht der aktuellen Entwicklung bedarf es einer fundierten Strategie.",
)

private val nativeInformalTokens = listOf("du", "dich", "dir", "dein", "deine", "deinen", "deinem", "hallo", "hi", "tschüss")
private val nativeFormalTokens = listOf("sie", "ihnen", "ihr", "ihre", "ihren", "ihrem", "sehr geehrte", "guten tag", "auf wiedersehen", "bitte")
private val nativeLowercaseNouns = listOf(
    "buch", "tisch", "haus", "wohnung", "kaffee", "wasser", "brot", "termin",
    "arzt", "arbeit", "zeit", "preis", "bahnhof", "schule", "straße", "meinung",
    "erfahrung", "familie", "freund", "tag", "stadt", "urlaub", "geld", "brief",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NativeReviewScreen(
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val prefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var inputText by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf(CefrLevel.B1) }
    var formalRegister by remember { mutableStateOf(true) }
    var report by remember { mutableStateOf<NativeReviewReport?>(null) }
    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(prefs)) }
    var earnedBanner by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Native Review Checklist",
            subtitle = "Structured fluency, register & grammar audit · $totalXp XP",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(com.example.core.tr("Target level"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CefrLevel.entries.filter { it != CefrLevel.A0 }.forEach { level ->
                                FilterChip(
                                    selected = selectedLevel == level,
                                    onClick = { selectedLevel = level },
                                    label = { Text(level.code) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("native_level_${level.code}"),
                                )
                            }
                        }

                        Text(com.example.core.tr("Register (Tone)"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = formalRegister,
                                onClick = { formalRegister = true },
                                label = { Text(com.example.core.tr("Sie (Formal)")) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("native_register_sie"),
                            )
                            FilterChip(
                                selected = !formalRegister,
                                onClick = { formalRegister = false },
                                label = { Text(com.example.core.tr("du (Informal)")) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("native_register_du"),
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            label = { Text(com.example.core.tr("Write or dictate German text")) },
                            placeholder = { Text("z. B. hallo herr müller, ich möchte ein termin machen") },
                            minLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("native_review_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak German sentence for review")
                                    }
                                    runCatching { speechLauncher.launch(intent) }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("native_review_mic_btn"),
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = "Dictate German", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr("Speak"))
                            }
                            Button(
                                onClick = {
                                    val evaluated = buildNativeReviewReport(
                                        raw = inputText,
                                        level = selectedLevel,
                                        formalRegister = formalRegister,
                                        supportLanguage = supportLanguage,
                                    )
                                    report = evaluated
                                    if (inputText.trim().length >= 5) {
                                        totalXp = LearnerGamificationStore.awardActivityXp(
                                            prefs = prefs,
                                            xpAmount = 20,
                                            questId = "q_listen",
                                            questDelta = 1,
                                        )
                                        earnedBanner = "+20 XP earned for structured review"
                                        onRecordMinutes(2)
                                    }
                                },
                                enabled = inputText.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("native_review_submit_btn"),
                            ) {
                                Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr("Run Checklist"))
                            }
                        }
                    }
                }
            }

            if (earnedBanner != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            earnedBanner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            item {
                val sample = nativePromptSamples.firstOrNull { it.first == selectedLevel.code }?.second
                    ?: nativePromptSamples.first().second
                OutlinedButton(
                    onClick = { inputText = sample },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("native_load_sample_btn"),
                ) {
                    Text(com.example.core.trf("Load {1} Sample Sentence", selectedLevel.code))
                }
            }

            report?.let { r ->
                item {
                    SectionHeading("Scores & Register Balance")
                }
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ScoreRow("Fluency & Grammar", r.fluencyPct)
                            ScoreRow("Politeness & Register (${if (formalRegister) "Sie" else "du"})", r.registerPct)
                            Text(
                                r.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    SectionHeading("Suggested Natural Version")
                }
                item {
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(com.example.core.tr("Original"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(inputText.trim(), style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(4.dp))
                                Text(com.example.core.tr("Natural Polish"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(r.naturalRewrite, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(
                                onClick = { onSpeak(r.naturalRewrite) },
                                modifier = Modifier.testTag("native_speak_rewrite_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear polished German")
                            }
                        }
                    }
                }

                item {
                    SectionHeading("5-Point Quality Checklist")
                }
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            r.checklist.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (item.passed) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                        contentDescription = if (item.passed) "Passed" else "Needs attention",
                                        tint = if (item.passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (r.suggestions.isNotEmpty()) {
                    item {
                        SectionHeading("Rule-by-Rule Notes")
                    }
                    items(r.suggestions.size) { index ->
                        val s = r.suggestions[index]
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    "${s.original}  →  ${s.suggested}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    s.rule,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ScoreRow(label: String, pct: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("$pct%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(
            progress = { (pct / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
    }
}

private fun buildNativeReviewReport(
    raw: String,
    level: CefrLevel,
    formalRegister: Boolean,
    supportLanguage: SupportLanguage,
): NativeReviewReport {
    val trimmed = raw.trim()
    val baseEval = DeterministicGermanChecker.evaluate(trimmed, level, supportLanguage)
    val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
    val lower = trimmed.lowercase(Locale.GERMAN)
    val suggestions = mutableListOf<NativeSuggestion>()
    var rewrite = trimmed

    // 1. Capitalization
    val uncapStart = trimmed.firstOrNull()?.isLowerCase() == true
    val uncapNouns = words.map { it.trim('.', ',', '!', '?', ';', ':') }
        .filter { it.lowercase(Locale.GERMAN) in nativeLowercaseNouns && it.firstOrNull()?.isLowerCase() == true }
        .distinct()
    val capPassed = !uncapStart && uncapNouns.isEmpty()
    if (uncapStart) {
        rewrite = rewrite.replaceFirstChar { it.titlecase(Locale.GERMAN) }
        suggestions += NativeSuggestion(
            original = trimmed.take(16),
            suggested = rewrite.take(16),
            rule = "Sentences always begin with a capital letter.",
        )
    }
    uncapNouns.forEach { noun ->
        val cap = noun.replaceFirstChar { it.titlecase(Locale.GERMAN) }
        rewrite = rewrite.replace(Regex("\\b${Regex.escape(noun)}\\b"), cap)
        suggestions += NativeSuggestion(
            original = noun,
            suggested = cap,
            rule = "All German nouns are capitalized (Großschreibung).",
        )
    }

    // 2. Verb V2 / End heuristic
    val hasSubConnector = Regex("\\b(weil|dass|obwohl|wenn|damit)\\b").containsMatchIn(lower)
    val hasComma = trimmed.contains(",")
    val verbPassed = if (hasSubConnector) hasComma && words.size >= 5 else words.size >= 2
    if (hasSubConnector && !hasComma) {
        suggestions += NativeSuggestion(
            original = "subordinate clause without comma",
            suggested = "add comma before weil/dass/obwohl",
            rule = "German always places a comma before subordinate conjunctions and kicks the verb to the end.",
        )
    }

    // 3. du / Sie consistency
    val hasInformal = nativeInformalTokens.any { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(lower) }
    val hasFormal = nativeFormalTokens.any {
        if (it.contains(" ")) lower.contains(it) else Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(lower)
    }
    val registerConflict = if (formalRegister) hasInformal else (hasFormal && lower.contains("ihnen"))
    val registerPassed = !registerConflict
    val registerPct = when {
        registerConflict -> 52
        formalRegister && hasFormal -> 96
        !formalRegister && hasInformal -> 95
        else -> 82
    }
    if (registerConflict) {
        suggestions += NativeSuggestion(
            original = if (formalRegister) "du/dich/dir" else "Sie/Ihnen",
            suggested = if (formalRegister) "Sie/Ihnen (formal)" else "du/dich/dir (informal)",
            rule = "Keep tone consistent throughout the message. Don't mix 'du' and 'Sie'.",
        )
    }

    // 4. Punctuation
    val punctPassed = trimmed.lastOrNull() in listOf('.', '!', '?')
    if (!punctPassed) {
        rewrite = "$rewrite."
        suggestions += NativeSuggestion(
            original = trimmed.takeLast(12),
            suggested = "${trimmed.takeLast(12)}.",
            rule = "Close sentences with '.', '!' or '?' to mark rhythm clearly.",
        )
    }

    // 5. Umlauts / Eszett spelling check
    val asciiUmlautHits = Regex("\\b\\w*(ae|oe|ue)\\w*\\b").findAll(lower)
        .map { it.value }
        .filter { it !in setOf("neue", "neue", "neuen", "neuer", "euer", "eure", "teuer", "feuer", "abenteuer", "bauern", "dauern", "sauer") }
        .toList()
    val umlautPassed = asciiUmlautHits.isEmpty()
    if (!umlautPassed) {
        suggestions += NativeSuggestion(
            original = asciiUmlautHits.first(),
            suggested = "use ä / ö / ü / ß",
            rule = "Standard German uses umlauts (ä, ö, ü) instead of ae/oe/ue when possible.",
        )
    }

    val checklist = listOf(
        NativeCheckItem(
            label = "Capitalization",
            passed = capPassed,
            detail = if (capPassed) "Sentence start and detected nouns are capitalized." else "Capitalize sentence start and nouns like ${uncapNouns.joinToString(", ").ifBlank { "first word" }}.",
        ),
        NativeCheckItem(
            label = "Verb V2 / End Order",
            passed = verbPassed,
            detail = if (verbPassed) "Clause structure and comma placement look solid." else "Place a comma before 'weil/dass/obwohl' and move the conjugated verb to the end.",
        ),
        NativeCheckItem(
            label = "du / Sie Consistency",
            passed = registerPassed,
            detail = if (registerPassed) "Tone aligns with ${if (formalRegister) "formal Sie" else "informal du"}." else "Mixed formal and informal pronouns detected.",
        ),
        NativeCheckItem(
            label = "Punctuation",
            passed = punctPassed,
            detail = if (punctPassed) "Ending punctuation is present." else "Add a period, exclamation mark, or question mark at the end.",
        ),
        NativeCheckItem(
            label = "Umlauts & Special Letters",
            passed = umlautPassed,
            detail = if (umlautPassed) "No ae/oe/ue substitutes detected." else "Prefer ä, ö, ü, ß over ASCII digraphs.",
        ),
    )

    val fluencyBonus = if (hasSubConnector && hasComma) 5 else 0
    val fluencyPct = (baseEval.score + fluencyBonus - if (!umlautPassed) 4 else 0).coerceIn(25, 100)
    return NativeReviewReport(
        fluencyPct = fluencyPct,
        registerPct = registerPct,
        checklist = checklist,
        suggestions = suggestions,
        summary = baseEval.feedback,
        naturalRewrite = rewrite,
    )
}
