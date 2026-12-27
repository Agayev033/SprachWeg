package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.database.DailyActivityEntity
import com.example.data.database.ExamAttemptEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StudyInsightsCard(
    activity: List<DailyActivityEntity>,
    lessons: List<LessonEntity>,
    flashcards: List<FlashcardEntity>,
    examAttempts: List<ExamAttemptEntity>,
) {
    val activityMap = remember(activity) { activity.associateBy { it.dateIso } }
    val last28Days = remember {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -27)
        (0 until 28).map {
            val iso = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            iso
        }
    }
    val weakestLevel = remember(lessons) {
        lessons.groupBy { it.cefrLevel }
            .mapValues { (_, list) -> if (list.isEmpty()) 1f else list.count { it.isCompleted }.toFloat() / list.size }
            .minByOrNull { it.value }
    }
    val weakestSkill = remember(examAttempts) {
        examAttempts.filter { it.totalQuestions > 0 }
            .groupBy { it.skill }
            .mapValues { (_, list) -> list.map { (it.score * 100f) / it.totalQuestions }.average() }
            .minByOrNull { it.value }
    }
    val lapsedCards = remember(flashcards) { flashcards.count { it.lapses > 0 } }
    val totalMinutes28 = remember(last28Days, activityMap) {
        last28Days.sumOf { activityMap[it]?.minutesStudied ?: 0 }
    }

    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(com.example.core.tr("28-Day Study Heatmap"), style = MaterialTheme.typography.titleMedium)
                Text(com.example.core.trf("{1} min total", totalMinutes28), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                last28Days.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { iso ->
                            val mins = activityMap[iso]?.minutesStudied ?: 0
                            val color = when {
                                mins <= 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                mins < 10 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                mins < 20 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
                                mins < 35 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(color),
                            )
                        }
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(com.example.core.tr("Weak-Topic Insights"), style = MaterialTheme.typography.labelLarge)
                    weakestLevel?.let { (lvl, ratio) ->
                        Text(com.example.core.trf("• Lowest lesson progress: {1} ({2}% completed)", lvl, (ratio * 100).toInt()), style = MaterialTheme.typography.bodySmall)
                    }
                    if (weakestSkill != null) {
                        Text(com.example.core.trf("• Lowest exam skill: {1} ({2}% avg)", weakestSkill.key, weakestSkill.value.toInt()), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(com.example.core.trf("• Flashcards needing extra care (lapsed): {1}", lapsedCards), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
