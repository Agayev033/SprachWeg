package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.GenderBadge
import com.example.ui.components.SubScreenHeader

/**
 * Pedagogical lesson engine following the structured multi-step flow:
 * Objectives -> Introduction -> Vocabulary & Audio -> Grammar -> Examples -> Listening
 * -> Fill-in Practice -> Speaking Prompt -> Short Assessment -> Completion & Revision.
 */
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
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage

    val stepTitles = listOf(
        "1. ${strings.lessonObjectivesTitle}",
        "2. ${strings.vocabVaultTitle}",
        "3. ${strings.lessonGrammarTitle}",
        "4. ${strings.lessonListeningTitle}",
        "5. ${strings.lessonPracticePrompt}",
        "6. ${strings.lessonSpeakingTitle}",
        "7. ${strings.lessonQuizTitle}",
        "8. ${strings.completedLabel}",
    )

    var step by remember(lesson.id) { mutableIntStateOf(lesson.lastStep.coerceIn(0, stepTitles.lastIndex)) }
    var fillInput by remember { mutableStateOf("") }
    var fillFeedback by remember { mutableStateOf<String?>(null) }
    var selectedQuizIdx by remember { mutableIntStateOf(-1) }
    var quizChecked by remember { mutableStateOf(false) }

    val localizedQuiz = remember(lesson.id, support) {
        CourseLocalization.lessonQuiz(lesson, support)
    }
    val lessonVocab = remember(lesson.vocabIdsCsv, allVocab) {
        val ids = lesson.vocabIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        allVocab.filter { it.id in ids }
    }
    val quizOptions = localizedQuiz.options
    val score = remember(quizChecked, selectedQuizIdx, fillInput) {
        var s = 40
        if (fillInput.trim().equals(lesson.fillBlankAnswer.trim(), ignoreCase = true)) s += 25
        if (selectedQuizIdx == lesson.quizCorrectIndex) s += 35
        s.coerceIn(30, 100)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = lesson.titleDe,
            subtitle = "${lesson.cefrLevel} • ${stepTitles[step]}",
            onBack = {
                onSaveStep(step)
                onBack()
            },
            trailing = { CefrBadge(lesson.cefrLevel) },
        )
        LinearProgressIndicator(
            progress = { (step + 1).toFloat() / stepTitles.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
        )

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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (currentStep) {
                    0 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.lessonObjectivesTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                    }

                    1 -> {
                        Text(strings.lessonAddVocabHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        lessonVocab.forEach { v ->
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            GenderBadge(v.article)
                                            Text(v.german, style = MaterialTheme.typography.headlineMedium)
                                        }
                                        IconButton(onClick = { onAddFlashcard(v) }) {
                                            Icon(Icons.Filled.BookmarkAdd, contentDescription = "Add to flashcards")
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
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        "EN: ${v.meaningEn}  •  AZ: ${v.meaningAz}  •  TR: ${v.meaningTr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (v.verbForms.isNotBlank()) {
                                        Text(v.verbForms, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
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

                    2 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.lessonGrammarTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    pickLocalized(support, lesson.grammarTipEn, lesson.grammarTipAz, lesson.grammarTipTr),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }

                    3 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.lessonListeningTitle, style = MaterialTheme.typography.titleMedium)
                                Text(lesson.audioScriptDe, style = MaterialTheme.typography.headlineMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AudioChipButton("${strings.playAudio} 1.0x", onClick = { onSpeak(lesson.audioScriptDe, 1.0f) })
                                    AudioChipButton("${strings.slowAudio} 0.7x", onClick = { onSpeak(lesson.audioScriptDe, 0.7f) })
                                }
                            }
                        }
                        lessonVocab.take(3).forEach { v ->
                            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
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

                    4 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.lessonPracticePrompt, style = MaterialTheme.typography.titleMedium)
                                Text(localizedQuiz.fillBlankPrompt, style = MaterialTheme.typography.headlineMedium)
                                OutlinedTextField(
                                    value = fillInput,
                                    onValueChange = { fillInput = it },
                                    label = { Text(strings.missingWordLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("lesson_fill_input"),
                                )
                                Button(
                                    onClick = {
                                        val ok = fillInput.trim().equals(lesson.fillBlankAnswer.trim(), ignoreCase = true)
                                        fillFeedback = if (ok) "${strings.correctLabel} (${lesson.fillBlankAnswer})"
                                        else "${strings.tryAgainLabel}: ${lesson.fillBlankAnswer}"
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(strings.checkAnswer)
                                }
                                fillFeedback?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (it.startsWith(strings.correctLabel)) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    5 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.lessonSpeakingTitle, style = MaterialTheme.typography.titleMedium)
                                Text(lesson.speakingPromptDe, style = MaterialTheme.typography.displayMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AudioChipButton(strings.playAudio, onClick = { onSpeak(lesson.speakingPromptDe, 0.95f) })
                                    AudioChipButton(strings.slowAudio, onClick = { onSpeak(lesson.speakingPromptDe, 0.65f) })
                                }
                                OutlinedButton(
                                    onClick = onOpenPronunciation,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null)
                                    Spacer(Modifier.padding(4.dp))
                                    Text(strings.openPronStudioBtn)
                                }
                            }
                        }
                    }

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
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isRight -> MaterialTheme.colorScheme.tertiaryContainer
                                            isWrong -> MaterialTheme.colorScheme.errorContainer
                                            selected -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            opt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(14.dp),
                                        )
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

                    7 -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(strings.lessonCompleteTitle, style = MaterialTheme.typography.headlineMedium)
                                Text("${strings.scoreLabel}: $score%", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    pickLocalized(support, lesson.revisionHintEn, lesson.revisionHintAz, lesson.revisionHintTr),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (step > 0) step-- else { onSaveStep(step); onBack() }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(50.dp),
            ) {
                Text(strings.previousLabel)
            }
            Button(
                onClick = {
                    if (step < stepTitles.lastIndex) {
                        step++
                        onSaveStep(step)
                    } else {
                        onComplete(score)
                        onBack()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(50.dp).testTag("lesson_next_button"),
            ) {
                Text(if (step < stepTitles.lastIndex) strings.nextLabel else strings.finishLabel)
            }
        }
    }
}
