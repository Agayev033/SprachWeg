package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.AchievementEntity
import com.example.data.database.DailyActivityEntity
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.theme.LocalIsPureBlack

@Composable
internal fun ProfileCalmHeroCard(
    level: CefrLevel,
    streakDays: Int,
    weeklyMinutes: Int,
    completedLessons: Int,
    totalLessons: Int,
    support: SupportLanguage,
    privacyNote: String,
) {
    val isPureBlack = LocalIsPureBlack.current
    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_profile_calm_1798192626107)
    } else null

    val levelProgress = if (totalLessons > 0) {
        (completedLessons.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val nextLevel = CefrLevel.entries.getOrNull(level.ordinal + 1)?.code ?: "C2+"
    val scrimBase = if (isPureBlack) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.surface

    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_profile_calm_1798192626107,
                contentDescription = "Calm study desk overlooking German hills",
                placeholder = heroPainter,
                error = heroPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                scrimBase.copy(alpha = if (isPureBlack) 0.25f else 0.14f),
                                scrimBase.copy(alpha = 0.88f),
                                scrimBase.copy(alpha = 0.99f),
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CefrBadge(level.code)
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            "${streakDays}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    pickLocalized(
                        support,
                        "Your Calm Learning Space",
                        "Sakit öyrənmə məkanın",
                        "Sakin Öğrenme Alanın",
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    privacyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        pickLocalized(
                            support,
                            "${level.code} → $nextLevel · $weeklyMinutes min this week",
                            "${level.code} → $nextLevel · bu həftə $weeklyMinutes dəq",
                            "${level.code} → $nextLevel · bu hafta $weeklyMinutes dk",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "${(levelProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { levelProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                )
            }
        }
    }
}

@Composable
internal fun CalmStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    sublabel: String,
    modifier: Modifier = Modifier,
) {
    EditorialCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun CalmStudyRhythmCard(
    activity: List<DailyActivityEntity>,
    dailyGoalMinutes: Int,
    dailyGoalCards: Int,
    support: SupportLanguage,
    onDailyGoalsChange: (Int, Int) -> Unit,
) {
    val bars = activity.take(7).reversed()
    val weeklyTotal = bars.sumOf { it.minutesStudied }
    val weeklyAvg = if (bars.isNotEmpty()) weeklyTotal / bars.size else 0
    val maxMin = maxOf(bars.maxOfOrNull { it.minutesStudied } ?: 10, dailyGoalMinutes, 10)

    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Column {
                        Text(
                            pickLocalized(support, "Study Rhythm", "Öyrənmə ritmi", "Çalışma Ritmi"),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            pickLocalized(
                                support,
                                "$weeklyTotal min total · ~$weeklyAvg min/day",
                                "$weeklyTotal dəq cəmi · ~$weeklyAvg dəq/gün",
                                "$weeklyTotal dk toplam · ~$weeklyAvg dk/gün",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                if (bars.isEmpty()) {
                    Text(
                        pickLocalized(
                            support,
                            "Complete a short session today to begin your calm rhythm.",
                            "Ritmini başlatmaq üçün bu gün qısa bir dərs bitir.",
                            "Ritmini başlatmak için bugün kısa bir çalışma yap.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                } else {
                    bars.forEach { d ->
                        val h = (d.minutesStudied.toFloat() / maxMin * 58f).coerceAtLeast(6f)
                        val metGoal = d.minutesStudied >= dailyGoalMinutes
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Text(
                                "${d.minutesStudied}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(h.dp)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(
                                        if (metGoal) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                d.dateIso.takeLast(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    pickLocalized(
                        support,
                        "Gentle daily time goal ($dailyGoalMinutes min)",
                        "Gündəlik vaxt hədəfi ($dailyGoalMinutes dəq)",
                        "Günlük süre hedefi ($dailyGoalMinutes dk)",
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10, 15, 20, 30, 45).forEach { min ->
                        FilterChip(
                            selected = dailyGoalMinutes == min,
                            onClick = { onDailyGoalsChange(min, dailyGoalCards) },
                            label = { Text("${min}m") },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    pickLocalized(
                        support,
                        "Daily flashcard pace ($dailyGoalCards cards)",
                        "Gündəlik kart hədəfi ($dailyGoalCards kart)",
                        "Günlük kart hedefi ($dailyGoalCards kart)",
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10, 15, 25, 40).forEach { cards ->
                        FilterChip(
                            selected = dailyGoalCards == cards,
                            onClick = { onDailyGoalsChange(dailyGoalMinutes, cards) },
                            label = { Text("$cards") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalmAchievementCard(
    achievement: AchievementEntity,
    support: SupportLanguage,
    modifier: Modifier = Modifier,
) {
    val pct = if (achievement.targetValue > 0) {
        (achievement.currentValue.toFloat() / achievement.targetValue.toFloat()).coerceIn(0f, 1f)
    } else 0f
    EditorialCard(
        modifier = modifier.width(210.dp),
        containerColor = if (achievement.isUnlocked) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (achievement.isUnlocked) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    pickLocalized(support, achievement.titleEn, achievement.titleAz, achievement.titleTr),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
            }
            Text(
                pickLocalized(support, achievement.descriptionEn, achievement.descriptionAz, achievement.descriptionTr),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
            )
            LinearProgressIndicator(
                progress = { pct },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (achievement.isUnlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            )
            Text(
                "${achievement.currentValue} / ${achievement.targetValue}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
