package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppStrings
import com.example.core.ThemeMode
import com.example.core.pickLocalized
import com.example.data.database.DailyActivityEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.LearnerGamificationStore
import com.example.data.extras.WidgetSnapshot
import com.example.data.preferences.UserSettings
import com.example.data.seed.DatabaseSeeder
import com.example.ui.theme.LocalGenderPalette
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
    onOpenCourses: () -> Unit = {},
    onOpenVideoCatalog: () -> Unit = {},
    onOpenDrills: () -> Unit = {},
    onOpenReader: () -> Unit = {},
    onOpenLearn: () -> Unit,
    onOpenGlobalSearch: () -> Unit = {},
    onSpeak: (String) -> Unit,
    onCycleTheme: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val support = com.example.core.LocalSupportLanguage.current
    val genderPalette = LocalGenderPalette.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    val totalXp = remember(gPrefs) { LearnerGamificationStore.loadXp(gPrefs) }

    val todayIso = remember { DatabaseSeeder.todayIso() }
    val todayMinutes = remember(activity, todayIso) {
        activity.firstOrNull { it.dateIso == todayIso }?.minutesStudied ?: 0
    }
    val goalMinutes = settings.dailyGoalMinutes.coerceAtLeast(5)
    val goalProgress = (todayMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)

    val dueCardsCount = remember(flashcards) {
        val now = System.currentTimeMillis()
        flashcards.count { it.nextReviewAt <= now }
    }

    val nextLesson = remember(lessons, settings.currentLevel) {
        lessons.firstOrNull { !it.isCompleted && it.cefrLevel == settings.currentLevel.code }
            ?: lessons.firstOrNull { !it.isCompleted }
            ?: lessons.firstOrNull()
    }

    val wordOfDay = remember(vocab) {
        if (vocab.isEmpty()) null
        else {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val nouns = vocab.filter { it.article.isNotBlank() }
            val pool = nouns.ifEmpty { vocab }
            pool[dayOfYear % pool.size]
        }
    }

    val (germanGreeting, warmSubline) = remember(support) {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Guten Morgen" to pickLocalized(
                support,
                "Take a calm moment with German.",
                "Alman dili ilə sakit bir səhər.",
                "Almanca ile sakin bir sabah.",
            )
            in 12..17 -> "Guten Tag" to pickLocalized(
                support,
                "One gentle step is plenty today.",
                "Bu gün kiçik bir addım bəsdir.",
                "Bugün küçük bir adım yeterli.",
            )
            else -> "Guten Abend" to pickLocalized(
                support,
                "Unwind with a few quiet words.",
                "Bir neçə sakit sözlə dincəl.",
                "Birkaç sakin kelimeyle dinlen.",
            )
        }
    }

    LaunchedEffect(wordOfDay, streakDays, dueCardsCount) {
        wordOfDay?.let {
            LearnerExtrasStore.saveWidgetSnapshot(
                context = context,
                snapshot = WidgetSnapshot(
                    germanWord = it.german,
                    article = it.article,
                    meaning = it.meaningEn,
                    streakDays = streakDays,
                    dueCards = dueCardsCount,
                ),
            )
        }
    }

    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_sanctuary_1798282037429)
    } else {
        null
    }

    val themeIcon = when (settings.themeMode) {
        ThemeMode.LIGHT -> Icons.Filled.LightMode
        ThemeMode.DARK -> Icons.Filled.DarkMode
        ThemeMode.BLACK -> Icons.Filled.Brightness4
        ThemeMode.SYSTEM -> Icons.Outlined.WbSunny
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Airy, warm editorial greeting (zero harsh header chrome)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = germanGreeting,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = warmSubline,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = settings.currentLevel.code,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    ) {
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier.testTag("home_theme_toggle"),
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Switch theme",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            QuietRhythmRow(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = pickLocalized(support, "Free courses", "Pulsuz kurslar", "Ücretsiz kurslar"),
                subtitle = pickLocalized(support, "Goethe & DW: download and open here", "Goethe və DW: yüklə və burada aç", "Goethe ve DW: indir ve burada aç"),
                done = false,
                onClick = onOpenCourses,
            )
        }

        // 2. Warm Illustrated Sanctuary Hero Card (sunlit window & coffee illustration)
        item {
            val heroSurface = MaterialTheme.colorScheme.surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10.6f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(heroSurface)
                    .clickable {
                        if (nextLesson != null) onOpenLesson(nextLesson.id) else onOpenLearn()
                    }
                    .testTag("home_hero_card"),
            ) {
                AsyncImage(
                    model = R.drawable.img_home_sanctuary_1798282037429,
                    contentDescription = "Sunlit German study desk",
                    placeholder = heroPainter,
                    error = heroPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Soft warm gradient wash on the left so serif text stays effortless to read
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to heroSurface.copy(alpha = 0.96f),
                                0.56f to heroSurface.copy(alpha = 0.84f),
                                0.85f to heroSurface.copy(alpha = 0.18f),
                                1.0f to Color.Transparent,
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(0.68f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = pickLocalized(support, "Up next · ${nextLesson?.cefrLevel ?: settings.currentLevel.code}", "Növbəti · ${nextLesson?.cefrLevel ?: settings.currentLevel.code}", "Sıradaki · ${nextLesson?.cefrLevel ?: settings.currentLevel.code}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = nextLesson?.titleDe ?: "Hallo & Willkommen",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = nextLesson?.let { pickLocalized(support, it.titleEn, it.titleAz, it.titleTr) }
                                ?: pickLocalized(support, "Begin at your own pace", "Öz tempində başla", "Kendi hızında başla"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.72f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { goalProgress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "$todayMinutes/${goalMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { if (nextLesson != null) onOpenLesson(nextLesson.id) else onOpenLearn() },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp).testTag("home_continue_cta"),
                        ) {
                            Text(
                                text = pickLocalized(support, "Continue", "Davam et", "Devam et"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Soft Tonal Pair — gentle sage & honey cards (no harsh borders)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenFlashcards)
                        .testTag("home_due_tile"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$dueCardsCount",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = pickLocalized(support, "Cards to gently review", "Təkrar üçün kart", "Tekrar edilecek kart"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenDrills)
                        .testTag("home_streak_tile"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${streakDays}d",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "$totalXp XP · ${pickLocalized(support, "keep the rhythm", "ritmi qoru", "ritmi koru")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                        )
                    }
                }
            }
        }

        // 4. Cozy Word of the Day spotlight
        if (wordOfDay != null) {
            val fullWord = "${wordOfDay.article} ${wordOfDay.german}".trim()
            val meaning = pickLocalized(support, wordOfDay.meaningEn, wordOfDay.meaningAz, wordOfDay.meaningTr)
            val exampleSentence = wordOfDay.exampleDe.takeIf { it.isNotBlank() }
            item {
                val dotColor = when (wordOfDay.article.lowercase()) {
                    "der" -> genderPalette.derText
                    "die" -> genderPalette.dieText
                    "das" -> genderPalette.dasText
                    else -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_wotd_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Text(
                                    text = pickLocalized(support, "Word of the day", "Günün sözü", "Günün kelimesi"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                IconButton(
                                    onClick = { onSpeak(fullWord) },
                                    modifier = Modifier.testTag("home_wotd_speak"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Hear pronunciation",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = fullWord,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = meaning,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (exampleSentence != null) {
                            Text(
                                text = "“$exampleSentence”",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }

        // 5. Quiet 4-Tile Quick Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WarmQuickIcon(
                    icon = Icons.Filled.Style,
                    label = pickLocalized(support, "Cards", "Kartlar", "Kartlar"),
                    tintBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    tintFg = MaterialTheme.colorScheme.onTertiaryContainer,
                    testTag = "home_quick_cards",
                    onClick = onOpenFlashcards,
                    modifier = Modifier.weight(1f),
                )
                WarmQuickIcon(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = pickLocalized(support, "Books", "Kitablar", "Kitaplar"),
                    tintBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    tintFg = MaterialTheme.colorScheme.onSecondaryContainer,
                    testTag = "home_quick_books",
                    onClick = onOpenReader,
                    modifier = Modifier.weight(1f),
                )
                WarmQuickIcon(
                    icon = Icons.Filled.Psychology,
                    label = pickLocalized(support, "Tutor", "AI", "Asistan"),
                    tintBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    tintFg = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTag = "home_quick_tutor",
                    onClick = onOpenAiTutor,
                    modifier = Modifier.weight(1f),
                )
                WarmQuickIcon(
                    icon = Icons.Filled.Search,
                    label = pickLocalized(support, "Find", "Axtar", "Ara"),
                    tintBg = MaterialTheme.colorScheme.surfaceVariant,
                    tintFg = MaterialTheme.colorScheme.onSurfaceVariant,
                    testTag = "home_quick_search",
                    onClick = onOpenGlobalSearch,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 6. Gentle Daily Rhythm (3 calm unhurried suggestions)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = pickLocalized(support, "What to do today", "Bu gün nə edək?", "Bugün ne yapalım?"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                QuietRhythmRow(
                    icon = Icons.Filled.Headphones,
                    title = pickLocalized(support, "Listen for a minute", "Bir dəqiqə dinlə", "Bir dakika dinle"),
                    subtitle = pickLocalized(support, "Soft speaking & ear warm-up", "Sakit dinləmə isinməsi", "Yumuşak dinleme ısınması"),
                    done = todayMinutes >= 2,
                    onClick = onOpenPronunciation,
                )
                QuietRhythmRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = pickLocalized(support, "Read a calm page", "Sakit bir səhifə oxu", "Sakin bir sayfa oku"),
                    subtitle = pickLocalized(support, "Pick any story at your level", "Səviyyənə uyğun hekayə", "Seviyene uygun hikâye"),
                    done = todayMinutes >= 10,
                    onClick = onOpenReader,
                )
                QuietRhythmRow(
                    icon = Icons.Filled.Style,
                    title = pickLocalized(support, "Flip a few cards", "Bir neçə kart çevir", "Birkaç kart çevir"),
                    subtitle = if (dueCardsCount > 0) "$dueCardsCount waiting gently" else pickLocalized(support, "All caught up for today", "Bu günlük hazırdır", "Bugünlük tamam"),
                    done = dueCardsCount == 0,
                    onClick = onOpenFlashcards,
                )
            }
        }
    }
}

@Composable
private fun WarmQuickIcon(
    icon: ImageVector,
    label: String,
    tintBg: Color,
    tintFg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tintBg,
            modifier = Modifier.size(60.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tintFg,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuietRhythmRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    done: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (done) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (done) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(com.example.core.tr(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(com.example.core.tr(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (done) "Done" else "Not done",
                tint = if (done) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
