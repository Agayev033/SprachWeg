package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.VocabEntry
import com.example.data.downloads.SubtitleParser

data class ChapterQuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
)

fun buildChapterCheckQuestions(
    paragraphs: List<String>,
    vocabIndex: Map<String, VocabEntry>,
    supportLanguage: SupportLanguage,
): List<ChapterQuizQuestion> {
    val allText = paragraphs.joinToString(" ")
    val tokens = allText.split(Regex("\\s+"))
        .map { it.trim(',', '.', '!', '?', ';', ':', '"', '„', '“', '(', ')') }
        .filter { it.length >= 4 }
        .distinctBy { SubtitleParser.normalizeWord(it) }

    val matched = tokens.mapNotNull { vocabIndex[SubtitleParser.normalizeWord(it)] }.distinctBy { it.german }.take(3)
    val allMeanings = vocabIndex.values.map { pickLocalized(supportLanguage, it.meaningEn, it.meaningAz, it.meaningTr) }.distinct()

    val questions = mutableListOf<ChapterQuizQuestion>()
    matched.forEach { entry ->
        val correctMeaning = pickLocalized(supportLanguage, entry.meaningEn, entry.meaningAz, entry.meaningTr)
        val distractors = allMeanings.filter { it != correctMeaning }.shuffled().take(3)
        if (distractors.size == 3) {
            val opts = (distractors + correctMeaning).shuffled()
            questions.add(
                ChapterQuizQuestion(
                    prompt = "What does \"${if (entry.article.isNotBlank()) "${entry.article} ${entry.german}" else entry.german}\" mean on this page?",
                    options = opts,
                    correctIndex = opts.indexOf(correctMeaning),
                )
            )
        }
    }

    if (questions.isEmpty()) {
        // Fallback fill-in-the-blank from the current page itself
        val sentence = allText.split(Regex("""(?<=[.!?])\s+""")).firstOrNull { it.split(Regex("\\s+")).size >= 5 }
        if (sentence != null) {
            val sWords = sentence.split(Regex("\\s+"))
            val targetWord = sWords.firstOrNull { it.length >= 5 }?.trim('.', ',', '!', '?') ?: sWords.last().trim('.', ',', '!', '?')
            val masked = sentence.replaceFirst(targetWord, "_____")
            val distractors = tokens.filter { !it.equals(targetWord, ignoreCase = true) }.shuffled().take(3)
            if (distractors.size == 3) {
                val opts = (distractors + targetWord).shuffled()
                questions.add(
                    ChapterQuizQuestion(
                        prompt = "Complete this sentence from the page:\n\"$masked\"",
                        options = opts,
                        correctIndex = opts.indexOf(targetWord),
                    )
                )
            }
        }
    }
    return questions
}

@Composable
fun ReaderChapterQuizDialog(
    paragraphs: List<String>,
    vocabIndex: Map<String, VocabEntry>,
    supportLanguage: SupportLanguage,
    onDismiss: () -> Unit,
) {
    val questions = remember(paragraphs) { buildChapterCheckQuestions(paragraphs, vocabIndex, supportLanguage) }
    var qIdx by remember { mutableIntStateOf(0) }
    var picked by remember(qIdx) { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.tr("Chapter Check Quiz")) },
        text = {
            if (questions.isEmpty()) {
                Text(com.example.core.tr("Read a bit further to unlock comprehension questions from this page."), style = MaterialTheme.typography.bodySmall)
            } else if (qIdx >= questions.size) {
                Text(com.example.core.trf("You scored {1} / {2} on this page!", score, questions.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            } else {
                val q = questions[qIdx]
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(com.example.core.trf("Question {1} / {2}", qIdx + 1, questions.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(q.prompt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    q.options.forEachIndexed { idx, opt ->
                        val bg = when {
                            picked < 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            idx == q.correctIndex -> MaterialTheme.colorScheme.primaryContainer
                            idx == picked -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            onClick = {
                                if (picked < 0) {
                                    picked = idx
                                    if (idx == q.correctIndex) score++
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(opt, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (questions.isNotEmpty() && qIdx < questions.size && picked >= 0) {
                TextButton(onClick = { qIdx++ }) { Text(com.example.core.tr(if (qIdx == questions.lastIndex) "See Score" else "Next →")) }
            } else {
                TextButton(onClick = onDismiss) { Text(com.example.core.tr("Close")) }
            }
        },
    )
}
