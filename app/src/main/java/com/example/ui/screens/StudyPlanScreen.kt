package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class StudyPlanDailyTask(
    val id: String,
    val title: String,
    val detail: String,
    val xpReward: Int,
)

private val studyPlanLevels = listOf("A1", "A2", "B1", "B2", "C1", "C2")
private val studyPlanBoards = listOf("Goethe", "TELC", "DTZ", "ÖSD", "TestDaF")
private val studyPlanDays = listOf(30, 60, 90, 120)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyPlanScreen(
    onBack: () -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val prefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var plan by remember { mutableStateOf(LearnerGamificationStore.loadStudyPlan(prefs)) }
    var totalXp by remember { mutableIntStateOf(LearnerGamificationStore.loadXp(prefs)) }

    val checkedSet = remember(plan.checkedTodayCsv) {
        plan.checkedTodayCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    val intensityFactor = when (plan.targetDays) {
        30 -> 2.0f
        60 -> 1.4f
        90 -> 1.0f
        else -> 0.8f
    }
    val levelFactor = when (plan.targetLevel) {
        "A1" -> 0.8f
        "A2" -> 0.95f
        "B1" -> 1.1f
        "B2" -> 1.3f
        "C1" -> 1.55f
        "C2" -> 1.8f
        else -> 1.0f
    }
    val dailyMinutes = ((30 * intensityFactor * levelFactor).toInt()).coerceIn(20, 150)
    val lessonsPerWeek = (4 * intensityFactor).toInt().coerceIn(3, 12)
    val cardsPerDay = ((15 * intensityFactor * levelFactor).toInt()).coerceIn(10, 60)
    val pagesPerDay = ((2 * intensityFactor * levelFactor).toInt()).coerceIn(1, 14)
    val speakingDrills = (1 * intensityFactor).toInt().coerceIn(1, 4)

    val todayTasks = remember(dailyMinutes, cardsPerDay, pagesPerDay, speakingDrills, plan.targetBoard, plan.targetLevel) {
        listOf(
            StudyPlanDailyTask("t_vocab", "Vocab & Cloze Review", "Complete $cardsPerDay spaced-repetition or cloze cards", 15),
            StudyPlanDailyTask("t_listen", "Audio & Dictation", "10+ min of German news, podcast, or audio-only drill", 20),
            StudyPlanDailyTask("t_read", "Graded Reading", "Read $pagesPerDay pages at ${plan.targetLevel} level", 15),
            StudyPlanDailyTask("t_speak", "Speaking / Pronunciation", "Complete $speakingDrills mic shadowing or minimal-pair round", 20),
            StudyPlanDailyTask("t_exam", "${plan.targetBoard} Exam Block", "Practice one timed writing or exam section", 25),
        )
    }

    val completedToday = todayTasks.count { it.id in checkedSet }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Study Plan Generator",
            subtitle = "${plan.targetBoard} ${plan.targetLevel} in ${plan.targetDays} days · $totalXp XP",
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
                        Text(com.example.core.tr("Target CEFR Level"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            studyPlanLevels.forEach { lvl ->
                                FilterChip(
                                    selected = plan.targetLevel == lvl,
                                    onClick = {
                                        val next = plan.copy(targetLevel = lvl)
                                        plan = next
                                        LearnerGamificationStore.saveStudyPlan(prefs, next)
                                    },
                                    label = { Text(lvl) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("plan_level_$lvl"),
                                )
                            }
                        }

                        Text(com.example.core.tr("Exam Board"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            studyPlanBoards.forEach { board ->
                                FilterChip(
                                    selected = plan.targetBoard == board,
                                    onClick = {
                                        val next = plan.copy(targetBoard = board)
                                        plan = next
                                        LearnerGamificationStore.saveStudyPlan(prefs, next)
                                    },
                                    label = { Text(board) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("plan_board_$board"),
                                )
                            }
                        }

                        Text(com.example.core.tr("Timeframe"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            studyPlanDays.forEach { days ->
                                FilterChip(
                                    selected = plan.targetDays == days,
                                    onClick = {
                                        val next = plan.copy(targetDays = days)
                                        plan = next
                                        LearnerGamificationStore.saveStudyPlan(prefs, next)
                                    },
                                    label = { Text(com.example.core.trf("{1} days", days)) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("plan_days_$days"),
                                )
                            }
                        }
                    }
                }
            }

            item { SectionHeading("Your Daily Targets") }

            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                com.example.core.trf("{1} {2} · {3}-Day Pace", plan.targetBoard, plan.targetLevel, plan.targetDays),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PlanMetricBox("Daily time", "$dailyMinutes min", Modifier.weight(1f))
                            PlanMetricBox("Lessons/wk", "$lessonsPerWeek", Modifier.weight(1f))
                            PlanMetricBox("Cards/day", "$cardsPerDay", Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PlanMetricBox("Reading", "$pagesPerDay pg/day", Modifier.weight(1f))
                            PlanMetricBox("Speaking", "$speakingDrills drills", Modifier.weight(1f))
                            PlanMetricBox("Done today", "$completedToday/${todayTasks.size}", Modifier.weight(1f))
                        }
                        LinearProgressIndicator(
                            progress = { completedToday.toFloat() / todayTasks.size.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                        )
                    }
                }
            }

            item { SectionHeading("Today's Checklist") }

            items(todayTasks.size) { index ->
                val task = todayTasks[index]
                val checked = task.id in checkedSet
                EditorialCard(
                    modifier = Modifier.fillMaxWidth().testTag("plan_task_${task.id}"),
                    onClick = {
                        val mutable = checkedSet.toMutableSet()
                        val newlyChecked = if (checked) {
                            mutable.remove(task.id)
                            false
                        } else {
                            mutable.add(task.id)
                            true
                        }
                        val next = plan.copy(checkedTodayCsv = mutable.joinToString(","))
                        plan = next
                        LearnerGamificationStore.saveStudyPlan(prefs, next)
                        if (newlyChecked) {
                            totalXp = LearnerGamificationStore.awardActivityXp(prefs, task.xpReward)
                            onRecordMinutes(5)
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(com.example.core.tr(task.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                task.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                com.example.core.tr(if (checked) "Done" else "+${task.xpReward} XP"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun PlanMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
