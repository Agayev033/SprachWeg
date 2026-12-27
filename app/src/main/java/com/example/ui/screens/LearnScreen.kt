package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.LessonEntity
import com.example.data.preferences.UserSettings
import com.example.data.seed.CourseCurriculumEngine
import com.example.data.seed.SeedVocabulary
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnScreen(
    settings: UserSettings,
    lessons: List<LessonEntity>,
    onOpenLesson: (String) -> Unit,
    onOpenGrammar: () -> Unit,
    onOpenListeningReading: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenCourseDownloads: () -> Unit = {},
    selectedUnitFocus: Int? = null,
    onClearUnitFocus: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    var selectedLevel by remember { mutableStateOf("ALL") }
    var selectedTrackCategory by remember { mutableStateOf("ALL") }
    var showAlphabet by remember { mutableStateOf(false) }
    var activeLetterChar by remember { mutableStateOf("Ä") }

    val collapsedUnits = remember { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(selectedUnitFocus) {
        if (selectedUnitFocus != null) {
            selectedLevel = "ALL"
            selectedTrackCategory = "ALL"
            collapsedUnits[selectedUnitFocus] = false
        }
    }

    val totalCount = lessons.size.coerceAtLeast(1)
    val completedCount = remember(lessons) { lessons.count { it.isCompleted } }
    val completionRatio = completedCount.toFloat() / totalCount.toFloat()
    val nextSuggested = remember(lessons, settings.currentLevel) {
        lessons.firstOrNull { !it.isCompleted && it.cefrLevel == settings.currentLevel.code }
            ?: lessons.firstOrNull { !it.isCompleted }
            ?: lessons.firstOrNull()
    }

    val trackFilterOptions = remember(support) {
        listOf(
            "ALL" to pickLocalized(support, "All Tracks", "Bütün kurslar", "Tüm Kurslar"),
            "core" to pickLocalized(support, "Core Path", "Əsas yol", "Ana Yol"),
            "story" to pickLocalized(support, "Story", "Hekayə", "Hikâye"),
            "integration" to pickLocalized(support, "Integration", "İnteqrasiya", "Uyum"),
            "work" to pickLocalized(support, "Workplace B2", "İş B2", "İş B2"),
            "grammar" to pickLocalized(support, "Grammar", "Qrammatika", "Dilbilgisi"),
            "dach" to "D-A-CH",
            "academic" to pickLocalized(support, "University", "Universitet", "Üniversite"),
        )
    }

    val filteredUnits = remember(lessons, selectedLevel, selectedTrackCategory, selectedUnitFocus) {
        val grouped = lessons
            .sortedWith(compareBy({ it.unitIndex }, { it.lessonIndex }, { it.id }))
            .groupBy { it.unitIndex }

        grouped.entries.mapNotNull { (unitIdx, unitLessons) ->
            if (selectedUnitFocus != null && unitIdx != selectedUnitFocus) return@mapNotNull null
            val info = CourseCurriculumEngine.trackForUnit(unitIdx, unitLessons.firstOrNull())
            if (selectedTrackCategory != "ALL" && info.categoryTag != selectedTrackCategory) return@mapNotNull null
            val levelFiltered = if (selectedLevel == "ALL") {
                unitLessons
            } else {
                unitLessons.filter { it.cefrLevel == selectedLevel }
            }
            if (levelFiltered.isEmpty()) null else Triple(info, unitLessons, levelFiltered)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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

        // Curriculum Progress Hero Card + Continue CTA
        item {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pickLocalized(
                                    support,
                                    "Your Learning Journey",
                                    "Öyrənmə yolunuz",
                                    "Öğrenme Yolculuğunuz",
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                pickLocalized(
                                    support,
                                    "$completedCount of $totalCount interactive lessons completed",
                                    "$totalCount dərsdən $completedCount tamamlanıb",
                                    "$totalCount dersten $completedCount tamamlandı",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                            Text(
                                "${(completionRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { completionRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    )

                    if (nextSuggested != null) {
                        Button(
                            onClick = { onOpenLesson(nextSuggested.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "${pickLocalized(support, "Continue", "Davam et", "Devam Et")}: ${nextSuggested.titleDe}",
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Quick Companion Strip: Grammar & Listening/Reading + Custom Import
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EditorialCard(modifier = Modifier.weight(1f), onClick = onOpenGrammar) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Spellcheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.grammarCenterTitle, style = MaterialTheme.typography.titleSmall)
                    }
                }
                EditorialCard(modifier = Modifier.weight(1f), onClick = onOpenListeningReading) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(strings.listeningReadingTitle, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // Compact Interactive A0 Alphabet Grid
        item {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showAlphabet = !showAlphabet }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.alphabetTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (showAlphabet) strings.alphabetCollapseHint else strings.alphabetExpandHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CefrBadge("A0")
                        Icon(
                            if (showAlphabet) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (showAlphabet) {
                        val activeLetter = SeedVocabulary.germanAlphabet.firstOrNull { it.upper == activeLetterChar }
                            ?: SeedVocabulary.germanAlphabet.first()

                        // Highlighted Active Letter Inspector
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${activeLetter.upper}${activeLetter.lower}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${activeLetter.name} · ${activeLetter.ipa}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        pickLocalized(support, activeLetter.soundHintEn, activeLetter.soundHintAz, activeLetter.soundHintTr),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "${activeLetter.exampleWord} — ${pickLocalized(support, activeLetter.exampleMeaningEn, activeLetter.exampleMeaningAz, activeLetter.exampleMeaningTr)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AudioChipButton(
                                    label = strings.hearLabel,
                                    onClick = { onSpeak("${activeLetter.upper}. ${activeLetter.exampleWord}") },
                                )
                            }
                        }

                        // Compact interactive letter tile grid
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SeedVocabulary.germanAlphabet.forEach { letter ->
                                val selected = letter.upper == activeLetterChar
                                Surface(
                                    onClick = {
                                        activeLetterChar = letter.upper
                                        onSpeak("${letter.upper}. ${letter.exampleWord}")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.primary
                                        letter.isSpecial -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            letter.upper,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (selected || letter.isSpecial) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                selected -> MaterialTheme.colorScheme.onPrimary
                                                letter.isSpecial -> MaterialTheme.colorScheme.onSecondaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Focused track banner when navigated directly from Courses tab
        if (selectedUnitFocus != null) {
            val focusInfo = CourseCurriculumEngine.trackForUnit(selectedUnitFocus, lessons.firstOrNull { it.unitIndex == selectedUnitFocus })
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${pickLocalized(support, "Track", "Kurs", "Kurs")}: ${pickLocalized(support, focusInfo.titleEn, focusInfo.titleAz, focusInfo.titleTr)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = onClearUnitFocus,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(pickLocalized(support, "Show All", "Hamısını göstər", "Tümünü Göster"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Track Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                trackFilterOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedTrackCategory == key && selectedUnitFocus == null,
                        onClick = {
                            onClearUnitFocus()
                            selectedTrackCategory = key
                        },
                        label = { Text(label) },
                    )
                }
            }
        }

        // CEFR Level Filter Chips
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

        // Grouped Course Track / Unit Modules
        items(filteredUnits, key = { it.first.unitIndex }) { (trackInfo, allUnitLessons, visibleLessons) ->
            val unitCompleted = allUnitLessons.count { it.isCompleted }
            val unitTotal = allUnitLessons.size.coerceAtLeast(1)
            val isCollapsed = collapsedUnits[trackInfo.unitIndex] ?: false

            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { collapsedUnits[trackInfo.unitIndex] = !isCollapsed }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CefrBadge(trackInfo.cefrBadge)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pickLocalized(support, trackInfo.titleEn, trackInfo.titleAz, trackInfo.titleTr),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                pickLocalized(support, trackInfo.subtitleEn, trackInfo.subtitleAz, trackInfo.subtitleTr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (unitCompleted == unitTotal) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                "$unitCompleted/$unitTotal",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (unitCompleted == unitTotal) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Icon(
                            if (isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { unitCompleted.toFloat() / unitTotal.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )

                    if (!isCollapsed) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleLessons.forEachIndexed { idx, lesson ->
                                Surface(
                                    onClick = { onOpenLesson(lesson.id) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (lesson.isCompleted) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lesson_card_${lesson.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (lesson.isCompleted) MaterialTheme.colorScheme.tertiaryContainer
                                                    else MaterialTheme.colorScheme.primaryContainer
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (lesson.isCompleted) {
                                                Icon(
                                                    Icons.Filled.CheckCircle,
                                                    contentDescription = strings.completedLabel,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            } else {
                                                Text(
                                                    "${idx + 1}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(lesson.titleDe, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                pickLocalized(support, lesson.titleEn, lesson.titleAz, lesson.titleTr),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (lesson.isCompleted) {
                                                Text(
                                                    "${strings.completedLabel} · ${lesson.bestScore}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                )
                                            } else if (lesson.lastStep > 0) {
                                                Text(
                                                    pickLocalized(
                                                        support,
                                                        "In progress · Step ${lesson.lastStep + 1}/8",
                                                        "Davam edir · Addım ${lesson.lastStep + 1}/8",
                                                        "Devam ediyor · Adım ${lesson.lastStep + 1}/8",
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = strings.startLesson,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

        // Import Custom JSON Course shortcut at bottom
        item {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenCourseDownloads,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            pickLocalized(
                                support,
                                "Import or Manage Course Packs",
                                "Kurs paketlərini idarə et",
                                "Kurs Paketlerini Yönet / İçe Aktar",
                            ),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            pickLocalized(
                                support,
                                "Add custom JSON lessons or check offline course storage",
                                "Fərdi JSON dərsləri əlavə edin və ya yaddaşı yoxlayın",
                                "Özel JSON dersleri ekleyin veya depolamayı yönetin",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
