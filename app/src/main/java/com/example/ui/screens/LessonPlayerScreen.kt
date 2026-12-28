package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.data.seed.CourseCurriculumEngine
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.GenderBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.LocalGenderPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonPlayerScreen(
    lesson: LessonEntity,
    allVocab: List<VocabEntry>,
    settings: UserSettings,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onAddFlashcard: (VocabEntry) -> Unit,
    onOpenPronunciation: () -> Unit,
    onSaveStep: (Int) -> Unit,
    onComplete: (Int) -> Unit,
    nextLesson: LessonEntity? = null,
    onOpenNextLesson: ((String) -> Unit)? = null,
) {
    BackHandler {
        onSaveStep(0)
        onBack()
    }
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    val genderPalette = LocalGenderPalette.current

    val stepLabels = listOf(
        pickLocalized(support, "Brief", "Giriş", "Giriş"),
        pickLocalized(support, "Words", "Sözlər", "Kelime"),
        pickLocalized(support, "Dialogue", "Dialoq", "Diyalog"),
        pickLocalized(support, "Build", "Qur", "Kur"),
        pickLocalized(support, "Fill-in", "Boşluq", "Boşluk"),
        pickLocalized(support, "Speak", "Danış", "Konuş"),
        pickLocalized(support, "Quiz", "Test", "Test"),
        pickLocalized(support, "Done", "Bitdi", "Bitti"),
    )

    val trackInfo = remember(lesson.id, lesson.unitIndex) {
        CourseCurriculumEngine.trackForUnit(lesson.unitIndex, lesson)
    }
    val localizedQuiz = remember(lesson.id, support) {
        CourseLocalization.lessonQuiz(lesson, support)
    }
    val lessonVocab = remember(lesson.id, lesson.vocabIdsCsv, allVocab) {
        val ids = lesson.vocabIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        allVocab.filter { it.id in ids }
    }
    val dialogueTurns = remember(lesson.id, lesson.audioScriptDe) {
        CourseCurriculumEngine.extractDialogueTurns(lesson)
    }
    val wordOrderEx = remember(lesson.id, support) {
        CourseCurriculumEngine.buildWordOrderExercise(lesson, support)
    }
    val articleChecks = remember(lesson.id, lessonVocab, support) {
        CourseCurriculumEngine.buildArticleChecks(lessonVocab, support)
    }

    var step by remember(lesson.id) { mutableIntStateOf(lesson.lastStep.coerceIn(0, stepLabels.lastIndex)) }
    val savedVocabIds = remember(lesson.id) { mutableStateMapOf<String, Boolean>() }
    var hideTranscript by remember(lesson.id) { mutableStateOf(false) }

    // Interactive Step 3: Word-Order Builder & Article Check
    var chosenTokenIndices by remember(lesson.id) { mutableStateOf<List<Int>>(emptyList()) }
    var wordOrderChecked by remember(lesson.id) { mutableStateOf(false) }
    var wordOrderSuccess by remember(lesson.id) { mutableStateOf(false) }
    val articlePicked = remember(lesson.id) { mutableStateMapOf<String, String>() }

    // Interactive Step 4: Fill-in with Umlaut Bar & Hint
    var fillInput by remember(lesson.id) { mutableStateOf("") }
    var fillChecked by remember(lesson.id) { mutableStateOf(false) }
    var fillSuccess by remember(lesson.id) { mutableStateOf(false) }
    var showFillHint by remember(lesson.id) { mutableStateOf(false) }

    // Interactive Step 5: Self-practice speak flag
    var spokeAloudChecked by remember(lesson.id) { mutableStateOf(false) }

    // Interactive Step 6: Quiz
    var selectedQuizIdx by remember(lesson.id) { mutableIntStateOf(-1) }
    var quizChecked by remember(lesson.id) { mutableStateOf(false) }

    val quizOptions = localizedQuiz.options
    val score = remember(
        wordOrderSuccess,
        articlePicked.toMap(),
        fillSuccess,
        selectedQuizIdx,
        spokeAloudChecked,
    ) {
        var total = 30
        if (wordOrderEx == null || wordOrderSuccess) total += 15
        if (articleChecks.isEmpty()) {
            total += 10
        } else {
            val rightArticles = articleChecks.count { articlePicked[it.vocabId] == it.correctArticle }
            total += ((rightArticles * 10) / articleChecks.size)
        }
        if (fillSuccess || fillInput.trim().equals(lesson.fillBlankAnswer.trim(), ignoreCase = true)) total += 20
        if (selectedQuizIdx == lesson.quizCorrectIndex) total += 20
        if (spokeAloudChecked) total += 5
        total.coerceIn(35, 100)
    }

    val xpEstimate = remember(score) { (25 + (score / 5)).coerceIn(25, 50) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = lesson.titleDe,
            subtitle = "${pickLocalized(support, trackInfo.titleEn, trackInfo.titleAz, trackInfo.titleTr)} · ${step + 1}/${stepLabels.size}",
            onBack = {
                onSaveStep(step)
                onBack()
            },
            trailing = { CefrBadge(lesson.cefrLevel) },
        )

        LinearProgressIndicator(
            progress = { (step + 1).toFloat() / stepLabels.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        // Clickable step selector pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            stepLabels.forEachIndexed { idx, label ->
                val isActive = idx == step
                val isPast = idx < step
                Surface(
                    onClick = {
                        step = idx
                        onSaveStep(idx)
                    },
                    shape = RoundedCornerShape(50),
                    color = when {
                        isActive -> MaterialTheme.colorScheme.primary
                        isPast -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = if (isPast) "✓ $label" else "${idx + 1}. $label",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isActive -> MaterialTheme.colorScheme.onPrimary
                                isPast -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            label = "lesson_step",
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (currentStep) {
                    // 0. Briefing & Grammar Spark
                    0 -> {
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CefrBadge(lesson.cefrLevel)
                                    Text(
                                        pickLocalized(support, lesson.titleEn, lesson.titleAz, lesson.titleTr),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Text(strings.lessonObjectivesTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    pickLocalized(support, lesson.objectivesEn, lesson.objectivesAz, lesson.objectivesTr),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.lessonIntroTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    pickLocalized(support, lesson.introEn, lesson.introAz, lesson.introTr),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(strings.lessonGrammarTitle, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    pickLocalized(support, lesson.grammarTipEn, lesson.grammarTipAz, lesson.grammarTipTr),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                        com.example.data.seed.lessonQuiz[lesson.id]?.let { LessonCheck(it) }
                        com.example.data.seed.LessonNotes.byLessonId[lesson.id].orEmpty().forEach { (title, body) ->
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(com.example.core.tr(title), style = MaterialTheme.typography.titleMedium)
                                    Text(com.example.core.tr(body), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }

                    // 1. Key Vocabulary + Save feedback
                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${lessonVocab.size} ${pickLocalized(support, "focus words", "əsas söz", "odak kelime")}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (lessonVocab.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        lessonVocab.forEach { v ->
                                            if (savedVocabIds[v.id] != true) {
                                                onAddFlashcard(v)
                                                savedVocabIds[v.id] = true
                                            }
                                        }
                                    },
                                ) {
                                    Text(pickLocalized(support, "Save all to Deck", "Hamısını karta at", "Tümünü Desteğe Ekle"))
                                }
                            }
                        }

                        if (lessonVocab.isEmpty()) {
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(lesson.speakingPromptDe, style = MaterialTheme.typography.headlineMedium)
                                    AudioChipButton(strings.playAudio, onClick = { onSpeak(lesson.speakingPromptDe, 1.0f) })
                                }
                            }
                        }

                        lessonVocab.forEach { v ->
                            val isSaved = savedVocabIds[v.id] == true
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                            GenderBadge(v.article)
                                            Text(v.german, style = MaterialTheme.typography.headlineMedium)
                                        }
                                        Surface(
                                            onClick = {
                                                onAddFlashcard(v)
                                                savedVocabIds[v.id] = true
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = if (isSaved) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Icon(
                                                    if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
                                                    contentDescription = "Add to flashcards",
                                                    tint = if (isSaved) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Text(
                                                    com.example.core.tr(if (isSaved) pickLocalized(support, "Saved", "Əlavə edildi", "Kaydedildi")
                                                    else pickLocalized(support, "Flashcard", "Kart", "Kart")),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isSaved) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        "${v.ipa}${if (v.plural.isNotBlank()) "  •  pl. ${v.plural}" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        pickLocalized(support, v.meaningEn, v.meaningAz, v.meaningTr),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    if (v.verbForms.isNotBlank()) {
                                        Text(v.verbForms, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                    if (v.exampleDe.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth().clickable { onSpeak(v.exampleDe, null) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(v.exampleDe, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                    Text(
                                                        pickLocalized(support, v.exampleEn, v.exampleAz, v.exampleTr),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AudioChipButton(strings.playAudio, onClick = {
                                            onSpeak(if (v.article.isNotBlank()) "${v.article} ${v.german}" else v.german, null)
                                        })
                                        AudioChipButton(strings.slowAudio, onClick = {
                                            onSpeak(if (v.article.isNotBlank()) "${v.article} ${v.german}" else v.german, 0.7f)
                                        })
                                    }
                                }
                            }
                        }
                    }

                    // 2. Interactive Dialogue & Blind Listening Mode
                    2 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(strings.lessonListeningTitle, style = MaterialTheme.typography.titleMedium)
                                    Surface(
                                        onClick = { hideTranscript = !hideTranscript },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                if (hideTranscript) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                com.example.core.tr(if (hideTranscript) pickLocalized(support, "Show text", "Mətni göstər", "Metni göster")
                                                else pickLocalized(support, "Blind listen", "Mətnsiz dinlə", "Metinsiz dinle")),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AudioChipButton("${strings.playAudio} 1.0x", onClick = { onSpeak(lesson.audioScriptDe, 1.0f) })
                                    AudioChipButton("${strings.slowAudio} 0.7x", onClick = { onSpeak(lesson.audioScriptDe, 0.7f) })
                                }

                                if (hideTranscript) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            pickLocalized(
                                                support,
                                                "Transcript hidden — listen carefully at 1.0x or 0.7x, then tap 'Show text' to verify what you caught.",
                                                "Mətn gizlədilib — diqqətlə dinləyin, sonra yoxlamaq üçün 'Mətni göstər' düyməsinə toxunun.",
                                                "Metin gizlendi — dikkatle dinleyin, ardından kontrol etmek için 'Metni göster'e dokunun.",
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        dialogueTurns.forEach { turn ->
                                            val alignEnd = !turn.isPrimarySpeaker
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
                                            ) {
                                                Surface(
                                                    onClick = { onSpeak(turn.textDe, null) },
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = if (turn.isPrimarySpeaker) {
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                                    } else {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                    },
                                                    modifier = Modifier.fillMaxWidth(0.92f),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            Text(
                                                                turn.speaker,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                            )
                                                            Text(turn.textDe, style = MaterialTheme.typography.bodyLarge)
                                                        }
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = strings.hearLabel,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (lessonVocab.isNotEmpty()) {
                            Text(
                                pickLocalized(support, "In Context", "Kontekstdə", "Bağlamda"),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            lessonVocab.take(3).forEach { v ->
                                EditorialCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSpeak(v.exampleDe, null) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(v.exampleDe, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                pickLocalized(support, v.exampleEn, v.exampleAz, v.exampleTr),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Interactive Sentence Builder + Noun Gender Quick-Check
                    3 -> {
                        if (wordOrderEx != null) {
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Text(
                                            pickLocalized(support, "Sentence Builder", "Cümlə qurucu", "Cümle Kurucu"),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                    }
                                    Text(wordOrderEx.promptLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                    // Answer Tray
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = when {
                                            wordOrderChecked && wordOrderSuccess -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                                            wordOrderChecked && !wordOrderSuccess -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
                                    ) {
                                        if (chosenTokenIndices.isEmpty()) {
                                            Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    pickLocalized(support, "Tap words below in order", "Aşağıdakı sözlərə ardıcıl toxunun", "Aşağıdaki kelimelere sırayla dokunun"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        } else {
                                            FlowRow(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                chosenTokenIndices.forEachIndexed { orderPos, srcIdx ->
                                                    val token = wordOrderEx.shuffledTokens[srcIdx]
                                                    Surface(
                                                        onClick = {
                                                            chosenTokenIndices = chosenTokenIndices.toMutableList().apply { removeAt(orderPos) }
                                                            wordOrderChecked = false
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                    ) {
                                                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                            Text(token, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Word Bank
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        wordOrderEx.shuffledTokens.forEachIndexed { srcIdx, token ->
                                            val used = srcIdx in chosenTokenIndices
                                            Surface(
                                                onClick = {
                                                    if (!used) {
                                                        chosenTokenIndices = chosenTokenIndices + srcIdx
                                                        wordOrderChecked = false
                                                    }
                                                },
                                                enabled = !used,
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (used) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                    Text(
                                                        token,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f) else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                chosenTokenIndices = emptyList()
                                                wordOrderChecked = false
                                            },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(pickLocalized(support, "Reset", "Sıfırla", "Sıfırla"))
                                        }
                                        Button(
                                            onClick = {
                                                val built = chosenTokenIndices.map { wordOrderEx.shuffledTokens[it] }
                                                wordOrderSuccess = built == wordOrderEx.correctTokens
                                                wordOrderChecked = true
                                                if (wordOrderSuccess) {
                                                    onSpeak(wordOrderEx.targetSentence, 1.0f)
                                                }
                                            },
                                            enabled = chosenTokenIndices.size == wordOrderEx.correctTokens.size,
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text(strings.checkAnswer)
                                        }
                                    }

                                    if (wordOrderChecked) {
                                        Text(
                                            if (wordOrderSuccess) "${strings.correctLabel} · ${wordOrderEx.targetSentence}"
                                            else "${strings.tryAgainLabel}: ${wordOrderEx.targetSentence}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (wordOrderSuccess) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }

                        if (articleChecks.isNotEmpty()) {
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        pickLocalized(support, "Quick Article Check", "Artikl yoxlaması", "Hızlı Artikel Kontrolü"),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    articleChecks.forEach { item ->
                                        val picked = articlePicked[item.vocabId]
                                        val answered = picked != null
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text("___ ${item.noun}", style = MaterialTheme.typography.titleMedium)
                                                Text(item.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                listOf("der", "die", "das").forEach { art ->
                                                    val isSelected = picked == art
                                                    val isCorrectChoice = art == item.correctArticle
                                                    val bg = when {
                                                        answered && isCorrectChoice -> MaterialTheme.colorScheme.tertiaryContainer
                                                        answered && isSelected && !isCorrectChoice -> MaterialTheme.colorScheme.errorContainer
                                                        art == "der" -> genderPalette.derBg.copy(alpha = 0.65f)
                                                        art == "die" -> genderPalette.dieBg.copy(alpha = 0.65f)
                                                        else -> genderPalette.dasBg.copy(alpha = 0.65f)
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            articlePicked[item.vocabId] = art
                                                            onSpeak("$art ${item.noun}", null)
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = bg,
                                                        modifier = Modifier.weight(1f).height(48.dp),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(art, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Fill-in with Umlaut Helper Bar + Hint
                    4 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.lessonPracticePrompt, style = MaterialTheme.typography.titleMedium)
                                Text(localizedQuiz.fillBlankPrompt, style = MaterialTheme.typography.headlineMedium)

                                OutlinedTextField(
                                    value = fillInput,
                                    onValueChange = {
                                        fillInput = it
                                        fillChecked = false
                                    },
                                    label = { Text(strings.missingWordLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("lesson_fill_input"),
                                )

                                // Umlaut helper keys
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf("ä", "ö", "ü", "ß", "Ä", "Ö", "Ü").forEach { ch ->
                                        Surface(
                                            onClick = { fillInput += ch; fillChecked = false },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(ch, style = MaterialTheme.typography.titleMedium)
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { showFillHint = !showFillHint },
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(pickLocalized(support, "Hint", "İpucu", "İpucu"))
                                    }
                                    Button(
                                        onClick = {
                                            val ok = fillInput.trim().equals(lesson.fillBlankAnswer.trim(), ignoreCase = true)
                                            fillSuccess = ok
                                            fillChecked = true
                                            if (ok) onSpeak(lesson.fillBlankAnswer, null)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Text(strings.checkAnswer)
                                    }
                                }

                                if (showFillHint && lesson.fillBlankAnswer.isNotBlank()) {
                                    val hintMask = "${lesson.fillBlankAnswer.take(2)}··· (${lesson.fillBlankAnswer.length} letters)"
                                    Text(
                                        hintMask,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }

                                if (fillChecked) {
                                    Text(
                                        if (fillSuccess) "${strings.correctLabel} (${lesson.fillBlankAnswer})"
                                        else "${strings.tryAgainLabel}: ${lesson.fillBlankAnswer}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (fillSuccess) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    // 5. Speaking & Shadowing
                    5 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.lessonSpeakingTitle, style = MaterialTheme.typography.titleMedium)
                                Text(lesson.speakingPromptDe, style = MaterialTheme.typography.displayMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AudioChipButton(strings.playAudio, onClick = { onSpeak(lesson.speakingPromptDe, 0.95f) })
                                    AudioChipButton(strings.slowAudio, onClick = { onSpeak(lesson.speakingPromptDe, 0.65f) })
                                }
                                Surface(
                                    onClick = { spokeAloudChecked = !spokeAloudChecked },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (spokeAloudChecked) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = if (spokeAloudChecked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            pickLocalized(
                                                support,
                                                "I practiced saying this aloud",
                                                "Bunu ucadan təkrar etdim",
                                                "Bunu sesli tekrar ettim",
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenPronunciation,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.openPronStudioBtn)
                                }
                            }
                        }
                    }

                    // 6. Final Quiz Check
                    6 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.lessonQuizTitle, style = MaterialTheme.typography.titleMedium)
                                Text(localizedQuiz.question, style = MaterialTheme.typography.bodyLarge)
                                quizOptions.forEachIndexed { idx, opt ->
                                    val selected = selectedQuizIdx == idx
                                    val isRight = quizChecked && idx == lesson.quizCorrectIndex
                                    val isWrong = quizChecked && selected && idx != lesson.quizCorrectIndex
                                    Surface(
                                        onClick = {
                                            selectedQuizIdx = idx
                                            quizChecked = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            isRight -> MaterialTheme.colorScheme.tertiaryContainer
                                            isWrong -> MaterialTheme.colorScheme.errorContainer
                                            selected -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                                modifier = Modifier.size(26.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(('A' + idx).toString(), style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                                if (quizChecked) {
                                    Text(
                                        if (selectedQuizIdx == lesson.quizCorrectIndex) strings.correctLabel
                                        else "${strings.tryAgainLabel}: ${quizOptions.getOrNull(lesson.quizCorrectIndex).orEmpty()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selectedQuizIdx == lesson.quizCorrectIndex) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    // 7. Completion & Continue Next Lesson
                    7 -> {
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(strings.lessonCompleteTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                                        Text(
                                            "${strings.scoreLabel}: $score%",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text(
                                            "+$xpEstimate XP",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                                Text(
                                    pickLocalized(support, lesson.revisionHintEn, lesson.revisionHintAz, lesson.revisionHintTr),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (nextLesson != null && onOpenNextLesson != null) {
                            EditorialCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onComplete(score)
                                    onOpenNextLesson(nextLesson.id)
                                },
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            pickLocalized(support, "Up Next", "Növbəti dərs", "Sıradaki Ders"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(nextLesson.titleDe, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            pickLocalized(support, nextLesson.titleEn, nextLesson.titleAz, nextLesson.titleTr),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (step > 0) {
                        step--
                        onSaveStep(step)
                    } else {
                        onSaveStep(step)
                        onBack()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(50.dp),
            ) {
                Text(strings.previousLabel)
            }
            Button(
                onClick = {
                    if (step < stepLabels.lastIndex) {
                        step++
                        onSaveStep(step)
                    } else {
                        onComplete(score)
                        onBack()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f).height(50.dp).testTag("lesson_next_button"),
            ) {
                Text(if (step < stepLabels.lastIndex) strings.nextLabel else strings.finishLabel)
            }
        }
    }
}

@Composable
private fun LessonCheck(quiz: Triple<String, String, String>) {
    val (question, right, wrong) = quiz
    var picked by remember(question) { mutableStateOf<String?>(null) }
    val options = remember(question) { listOf(right, wrong).shuffled() }
    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text("${com.example.core.tr("Quick check")}: ${com.example.core.tr(question)}", style = MaterialTheme.typography.titleMedium)
            options.forEach { option ->
                androidx.compose.material3.OutlinedButton(onClick = { picked = option }, modifier = Modifier.fillMaxWidth()) { Text(com.example.core.tr(option)) }
            }
            picked?.let { Text(com.example.core.tr(if (it == right) "Correct!" else "Not quite, try again.")) }
        }
    }
}
