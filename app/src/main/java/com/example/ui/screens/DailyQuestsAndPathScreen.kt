package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.ExamAttemptEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import com.example.data.database.WritingSubmissionEntity
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

@Composable
fun DailyQuestsAndPathScreen(
    targetLevelCode: String,
    lessons: List<LessonEntity>,
    flashcards: List<FlashcardEntity>,
    examAttempts: List<ExamAttemptEntity>,
    writingSubmissions: List<WritingSubmissionEntity>,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val prefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(prefs)) }
    var quests by remember { mutableStateOf(LearnerGamificationStore.loadDailyQuests(prefs)) }
    val rank = remember(totalXp) { LearnerGamificationStore.rankForXp(totalXp) }

    val completedLessons = remember(lessons) { lessons.count { it.isCompleted } }
    val masteredCards = remember(flashcards) { flashcards.count { it.repetitions >= 2 } }
    val avgExamPct = remember(examAttempts) {
        val valid = examAttempts.filter { it.totalQuestions > 0 }
        if (valid.isEmpty()) 0 else valid.map { it.score * 100 / it.totalQuestions }.average().toInt()
    }
    val readiness = remember(targetLevelCode, completedLessons, lessons.size, masteredCards, flashcards.size, avgExamPct, writingSubmissions.size) {
        LearnerGamificationStore.computeExamReadinessPercent(
            targetLevelCode = targetLevelCode,
            completedLessons = completedLessons,
            totalLessons = lessons.size,
            masteredCards = masteredCards,
            totalCards = flashcards.size,
            avgExamPct = avgExamPct,
            writingCount = writingSubmissions.size,
        )
    }

    val groupedUnits = remember(lessons) { lessons.groupBy { it.cefrLevel }.entries.toList() }
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Quests, Path & Readiness",
            subtitle = "Rank: ${rank.title} · Lv.${rank.levelNumber} · $totalXp XP",
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // XP & Rank card
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(com.example.core.trf("{1} · Level {2}", rank.title, rank.levelNumber), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(com.example.core.trf("{1} total XP · {2}/{3} to next level", totalXp, rank.currentLevelXp, rank.nextLevelXp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { rank.currentLevelXp.toFloat() / rank.nextLevelXp },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        )
                    }
                }
            }

            // Exam Readiness Gauge
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(trackColor, -90f, 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(primaryColor, -90f, (readiness / 100f) * 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Text("$readiness%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(com.example.core.trf("{1} Exam Readiness", targetLevelCode), style = MaterialTheme.typography.titleMedium)
                            Text(com.example.core.trf("Lessons: {1}/{2} · Mastered cards: {3}", completedLessons, lessons.size, masteredCards), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Avg exam: ${if (examAttempts.isEmpty()) "—" else "$avgExamPct%"} · Writing checks: ${writingSubmissions.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Daily Quests
            item { SectionHeading("Daily Quests") }
            items(quests, key = { it.id }) { q ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.core.tr(q.title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text("+${q.xpReward} XP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { (q.progress.toFloat() / q.target).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${q.progress}/${q.target}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (q.claimed) {
                                Text(com.example.core.tr("Claimed ✓"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            } else if (q.progress >= q.target) {
                                Button(
                                    onClick = {
                                        val (nxp, nq) = LearnerGamificationStore.claimQuest(prefs, q.id)
                                        totalXp = nxp
                                        quests = nq
                                    },
                                    modifier = Modifier.height(48.dp).testTag("claim_quest_${q.id}"),
                                ) { Text(com.example.core.tr("Claim XP")) }
                            }
                        }
                    }
                }
            }

            // Visual Lesson Skill Tree / Crown Path
            item { SectionHeading("Lesson Skill Tree") }
            groupedUnits.forEach { (level, unitLessons) ->
                val done = unitLessons.count { it.isCompleted }
                item(key = "unit_$level") {
                    val crownTier = when {
                        unitLessons.isNotEmpty() && done == unitLessons.size -> "Gold Crown" to Color(0xFFD97706)
                        done >= (unitLessons.size / 2).coerceAtLeast(1) -> "Silver Crown" to Color(0xFF64748B)
                        done >= 1 -> "Bronze Crown" to Color(0xFFB45309)
                        else -> "Start Unit" to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        CefrBadge(level)
                        Text(com.example.core.trf("{1} Path ({2}/{3})", level, done, unitLessons.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = crownTier.second, modifier = Modifier.size(18.dp))
                        Text(crownTier.first, style = MaterialTheme.typography.labelSmall, color = crownTier.second)
                    }
                }
                items(unitLessons, key = { "path_${it.id}" }) { lesson ->
                    EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenLesson(lesson.id) }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (lesson.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (lesson.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = if (lesson.isCompleted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lesson.titleDe, style = MaterialTheme.typography.titleSmall)
                                Text(lesson.titleEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (lesson.isCompleted) {
                                Text("${lesson.bestScore}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
