package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.DailyActivityEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.data.seed.DatabaseSeeder
import com.example.ui.components.CefrBadge
import com.example.ui.components.ConnectionPill
import com.example.ui.components.EditorialCard
import com.example.ui.components.GenderBadge
import com.example.ui.components.SectionHeading
import java.util.Calendar

@Composable
fun HomeScreen(
    settings: UserSettings,
    isOnline: Boolean,
    lessons: List<LessonEntity>,
    vocab: List<VocabEntry>,
    flashcards: List<FlashcardEntity>,
    activity: List<DailyActivityEntity>,
    downloads: List<DownloadItemEntity>,
    streakDays: Int,
    onOpenLesson: (String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenVideoCatalog: () -> Unit = {},
    onOpenLearn: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage
    val todayIso = remember { DatabaseSeeder.todayIso() }
    val todayActivity = activity.firstOrNull { it.dateIso == todayIso }
    val minutesToday = todayActivity?.minutesStudied ?: 0
    val goalProgress = (minutesToday.toFloat() / settings.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(goalProgress, animationSpec = tween(600), label = "goal_ring")

    val nextLesson = lessons.firstOrNull { !it.isCompleted && it.cefrLevel == settings.currentLevel.code }
        ?: lessons.firstOrNull { !it.isCompleted }
        ?: lessons.firstOrNull()

    val completedLessons = lessons.count { it.isCompleted }
    val dueCardsCount = flashcards.count { it.nextReviewAt <= System.currentTimeMillis() }
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val wordOfDay = remember(vocab, dayOfYear) {
        if (vocab.isEmpty()) null else vocab[dayOfYear % vocab.size]
    }
    val completedPacks = downloads.count { it.status == "completed" }

    val heroPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_home_hero_1798155610938) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Editorial Masthead
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${settings.currentLevel.code} · ${settings.currentLevel.germanName} · ${support.shortCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ConnectionPill(isOnline = isOnline, offlineOnly = settings.offlineModeOnly)
            }
        }

        // Hero Banner with Continue Learning
        item {
            EditorialCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_continue_card"),
                onClick = { nextLesson?.let { onOpenLesson(it.id) } },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.img_home_hero_1798155610938,
                        contentDescription = "SprachWeg courtyard library banner",
                        placeholder = heroPainter,
                        error = heroPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CefrBadge(nextLesson?.cefrLevel ?: settings.currentLevel.code)
                            Text(
                                text = strings.continueLearning,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column {
                            Text(
                                text = nextLesson?.titleDe ?: "Willkommen",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = nextLesson?.let { pickLocalized(support, it.titleEn, it.titleAz, it.titleTr) } ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { nextLesson?.let { onOpenLesson(it.id) } },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("home_start_lesson_btn"),
                        ) {
                            Text(strings.startLesson)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Daily Goal Ring + Streak & Progress Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EditorialCard(modifier = Modifier.weight(1.15f)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val ringColor = MaterialTheme.colorScheme.tertiary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Box(
                            modifier = Modifier.size(62.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(trackColor, -90f, 360f, false, style = stroke)
                                drawArc(ringColor, -90f, 360f * animatedProgress, false, style = stroke)
                            }
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column {
                            Text(strings.dailyGoal, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$minutesToday / ${settings.dailyGoalMinutes} ${strings.minutesShort}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    "$streakDays ${strings.streakLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                EditorialCard(
                    modifier = Modifier.weight(0.85f),
                    onClick = onOpenFlashcards,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(
                            Icons.Filled.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = dueCardsCount.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = strings.flashcardsDue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Quick Studio Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickStudioTile(
                    title = strings.quickSpeak,
                    icon = Icons.Filled.Mic,
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenPronunciation,
                    modifier = Modifier.weight(1f),
                )
                QuickStudioTile(
                    title = strings.quickAiTutor,
                    icon = Icons.Filled.Psychology,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAiTutor,
                    modifier = Modifier.weight(1f),
                )
                QuickStudioTile(
                    title = strings.quickOffline,
                    icon = Icons.Filled.DownloadDone,
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Direct Video Catalog Card on Main Screen
        item {
            val savedMediaCount = downloads.count { it.category == "media_pack" && it.status == "completed" && it.localPath.isNotBlank() }
            EditorialCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_video_catalog_card"),
                onClick = onOpenVideoCatalog,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.OndemandVideo,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            pickLocalized(support, "Video Catalog", "Video kataloq", "Video Kataloğu"),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (savedMediaCount > 0) {
                                pickLocalized(
                                    support,
                                    "$savedMediaCount downloaded · Full screen & .srt/.vtt subtitles",
                                    "$savedMediaCount yüklənib · Tam ekran və altyazı dəstəyi",
                                    "$savedMediaCount indirildi · Tam ekran ve altyazı desteği",
                                )
                            } else {
                                pickLocalized(
                                    support,
                                    "Offline videos, full screen, subtitles & open German channels",
                                    "Oflayn videolar, tam ekran, altyazı və açıq alman kanalları",
                                    "Çevrimdışı videolar, tam ekran, altyazı ve açık kanallar",
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Today's Word Editorial Card
        if (wordOfDay != null) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    strings.todaysWord,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CefrBadge(wordOfDay.cefrLevel)
                                GenderBadge(wordOfDay.article)
                            }
                            IconButton(
                                onClick = {
                                    onSpeak(if (wordOfDay.article.isNotBlank()) "${wordOfDay.article} ${wordOfDay.german}" else wordOfDay.german)
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = strings.playAudio)
                            }
                        }
                        Text(
                            text = wordOfDay.german,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = wordOfDay.ipa,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pickLocalized(support, wordOfDay.meaningEn, wordOfDay.meaningAz, wordOfDay.meaningTr),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "EN: ${wordOfDay.meaningEn}  •  AZ: ${wordOfDay.meaningAz}  •  TR: ${wordOfDay.meaningTr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(wordOfDay.exampleDe, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    pickLocalized(support, wordOfDay.exampleEn, wordOfDay.exampleAz, wordOfDay.exampleTr),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Progress Overview Strip
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val ratio = if (lessons.isEmpty()) 0f else completedLessons.toFloat() / lessons.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            strings.curriculumTitle,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "$completedLessons / ${lessons.size} ${strings.lessonsLabel} • $completedPacks ${strings.quickOffline.lowercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }

        // Recommended Lessons
        item {
            SectionHeading(
                title = strings.recommendedLessons,
                actionLabel = strings.openLabel,
                onAction = onOpenLearn,
            )
        }
        items(lessons.take(3), key = { it.id }) { lesson ->
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenLesson(lesson.id) },
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (lesson.isCompleted) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (lesson.isCompleted) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CefrBadge(lesson.cefrLevel)
                            if (lesson.isCompleted) {
                                Text(
                                    "${strings.completedLabel} · ${lesson.bestScore}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(lesson.titleDe, style = MaterialTheme.typography.titleMedium)
                        Text(
                            pickLocalized(support, lesson.titleEn, lesson.titleAz, lesson.titleTr),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickStudioTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EditorialCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
