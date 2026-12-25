package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.ui.components.EditorialCard

@Composable
fun PracticeHubScreen(
    dueCardsCount: Int,
    downloadedMediaCount: Int = 0,
    supportLanguage: SupportLanguage = SupportLanguage.EN,
    onOpenVideoCatalog: () -> Unit = {},
    onOpenFlashcards: () -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenWriting: () -> Unit,
    onOpenExams: () -> Unit,
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(strings.practiceHubTitle, style = MaterialTheme.typography.displayMedium)
                Text(
                    strings.practiceHubSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            PracticeToolCard(
                title = pickLocalized(supportLanguage, "Video Catalog", "Video kataloq", "Video Kataloğu"),
                subtitle = if (downloadedMediaCount > 0) {
                    pickLocalized(
                        supportLanguage,
                        "$downloadedMediaCount saved offline · Full-screen player & .srt/.vtt subtitles",
                        "$downloadedMediaCount oflayn yüklənib · Tam ekran pleyer və altyazılar",
                        "$downloadedMediaCount çevrimdışı kayıt · Tam ekran oynatıcı ve altyazılar",
                    )
                } else {
                    pickLocalized(
                        supportLanguage,
                        "Watch downloaded videos, full-screen playback, subtitles & open channels",
                        "Yüklənmiş videolar, tam ekran oxutma, altyazılar və açıq kanallar",
                        "İndirilen videolar, tam ekran oynatma, altyazılar ve açık kanallar",
                    )
                },
                icon = Icons.Filled.OndemandVideo,
                tint = MaterialTheme.colorScheme.primary,
                testTag = "practice_video_catalog_card",
                onClick = onOpenVideoCatalog,
            )
        }
        item {
            PracticeToolCard(
                title = strings.flashcardsTitle,
                subtitle = "$dueCardsCount ${strings.cardsLabel} · ${strings.flashcardsSubtitle}",
                icon = Icons.Filled.Style,
                tint = MaterialTheme.colorScheme.primary,
                testTag = "practice_flashcards_card",
                onClick = onOpenFlashcards,
            )
        }
        item {
            PracticeToolCard(
                title = strings.pronunciationTitle,
                subtitle = strings.pronunciationSubtitle,
                icon = Icons.Filled.Mic,
                tint = MaterialTheme.colorScheme.secondary,
                testTag = "practice_pronunciation_card",
                onClick = onOpenPronunciation,
            )
        }
        item {
            PracticeToolCard(
                title = strings.aiTutorTitle,
                subtitle = strings.aiTutorSubtitle,
                icon = Icons.Filled.Psychology,
                tint = MaterialTheme.colorScheme.tertiary,
                testTag = "practice_ai_tutor_card",
                onClick = onOpenAiTutor,
            )
        }
        item {
            PracticeToolCard(
                title = strings.writingCenterTitle,
                subtitle = strings.writingSubtitle,
                icon = Icons.Filled.EditNote,
                tint = MaterialTheme.colorScheme.primary,
                testTag = "practice_writing_card",
                onClick = onOpenWriting,
            )
        }
        item {
            PracticeToolCard(
                title = strings.examPrepTitle,
                subtitle = strings.examSubtitle,
                icon = Icons.Filled.Quiz,
                tint = MaterialTheme.colorScheme.secondary,
                testTag = "practice_exams_card",
                onClick = onOpenExams,
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun PracticeToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    EditorialCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
