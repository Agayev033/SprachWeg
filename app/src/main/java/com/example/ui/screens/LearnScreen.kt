package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.LessonEntity
import com.example.data.preferences.UserSettings
import com.example.data.seed.SeedVocabulary
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading

@Composable
fun LearnScreen(
    settings: UserSettings,
    lessons: List<LessonEntity>,
    onOpenLesson: (String) -> Unit,
    onOpenGrammar: () -> Unit,
    onOpenListeningReading: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenCourseDownloads: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage
    var selectedLevel by remember { mutableStateOf("ALL") }
    var showAlphabet by remember { mutableStateOf(false) }

    val filteredLessons = remember(lessons, selectedLevel) {
        if (selectedLevel == "ALL") lessons else lessons.filter { it.cefrLevel == selectedLevel }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(strings.navLearn, style = MaterialTheme.typography.displayMedium)
                Text(
                    strings.learnSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Companion Centers: Grammar & Listening/Reading & Alphabet toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EditorialCard(modifier = Modifier.weight(1f), onClick = onOpenGrammar) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.Spellcheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(strings.grammarCenterTitle, style = MaterialTheme.typography.titleSmall)
                    }
                }
                EditorialCard(modifier = Modifier.weight(1f), onClick = onOpenListeningReading) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.height(6.dp))
                        Text(strings.listeningReadingTitle, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // Offline installable course packs shortcut
        item {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenCourseDownloads,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            pickLocalized(
                                support,
                                "Install Extra Offline Courses",
                                "Əlavə oflayn kurslar quraşdır",
                                "Ek Çevrimdışı Kurslar Kur",
                            ),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            pickLocalized(
                                support,
                                "6 original tracks (24 lessons): Story, Integration, Beruf B2, Grammar, D-A-CH & C1",
                                "6 orijinal kurs (24 dərs): Hekayə, İnteqrasiya, Beruf B2, Qrammatika, D-A-CH və C1",
                                "6 özgün kurs (24 ders): Hikâye, Uyum, Beruf B2, Dilbilgisi, D-A-CH ve C1",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = strings.openLabel, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Interactive Stage-0 Alphabet Card
        item {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showAlphabet = !showAlphabet },
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.alphabetTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (showAlphabet) strings.alphabetCollapseHint else strings.alphabetExpandHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CefrBadge("A0")
                }
            }
        }

        if (showAlphabet) {
            items(SeedVocabulary.germanAlphabet, key = { it.upper }) { letter ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (letter.isSpecial) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${letter.upper}${letter.lower}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (letter.isSpecial) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${letter.name}  •  ${letter.ipa}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                pickLocalized(support, letter.soundHintEn, letter.soundHintAz, letter.soundHintTr),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                "${letter.exampleWord} — ${pickLocalized(support, letter.exampleMeaningEn, letter.exampleMeaningAz, letter.exampleMeaningTr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AudioChipButton(
                            label = strings.hearLabel,
                            onClick = { onSpeak("${letter.upper}. ${letter.exampleWord}") },
                        )
                    }
                }
            }
        }

        // Level filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedLevel == "ALL",
                    onClick = { selectedLevel = "ALL" },
                    label = { Text(strings.allLevelsLabel) },
                )
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl.code,
                        onClick = { selectedLevel = lvl.code },
                        label = { Text(lvl.code) },
                        modifier = Modifier.testTag("learn_level_${lvl.code}"),
                    )
                }
            }
        }

        item {
            SectionHeading(title = "${filteredLessons.size} ${strings.lessonsLabel}")
        }

        items(filteredLessons, key = { it.id }) { lesson ->
            EditorialCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_card_${lesson.id}"),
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
                            .clip(CircleShape)
                            .background(
                                if (lesson.isCompleted) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (lesson.isCompleted) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (lesson.isCompleted) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CefrBadge(lesson.cefrLevel)
                            Text(
                                pickLocalized(support, lesson.unitTitleEn, lesson.unitTitleAz, lesson.unitTitleTr),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(lesson.titleDe, style = MaterialTheme.typography.titleMedium)
                        Text(
                            pickLocalized(support, lesson.titleEn, lesson.titleAz, lesson.titleTr),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (lesson.isCompleted) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${strings.completedLabel} · ${lesson.bestScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = strings.startLesson,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
