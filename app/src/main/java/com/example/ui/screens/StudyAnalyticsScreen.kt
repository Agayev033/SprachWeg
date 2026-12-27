package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.DailyActivityEntity
import com.example.data.database.FlashcardEntity
import com.example.data.extras.LearnerGamificationStore
import com.example.data.extras.PolyglotExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StudyAnalyticsScreen(
    activity: List<DailyActivityEntity>,
    flashcards: List<FlashcardEntity>,
    streakDays: Int,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }
    val totalXp = remember(gPrefs) { LearnerGamificationStore.loadXp(gPrefs) }
    val rank = remember(totalXp) { LearnerGamificationStore.rankForXp(totalXp) }

    val activityMap = remember(activity) { activity.associateBy { it.dateIso } }
    val totalMinutes = remember(activity) { activity.sumOf { it.minutesStudied } }
    val totalCardsReviewed = remember(activity) { activity.sumOf { it.cardsReviewed } }
    val maturedCount = remember(flashcards) { flashcards.count { it.intervalDays >= 7 } }
    val retentionPct = remember(flashcards) {
        val reviewed = flashcards.filter { it.repetitions > 0 || it.lapses > 0 }
        if (reviewed.isEmpty()) 0 else {
            val totalTries = reviewed.sumOf { it.repetitions + it.lapses }.coerceAtLeast(1)
            ((reviewed.sumOf { it.repetitions } * 100) / totalTries).coerceIn(0, 100)
        }
    }

    // Build 12 weeks x 7 days (84 days ending today)
    val heatmapValues = remember(activityMap) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val list = mutableListOf<Int>()
        for (i in 83 downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -i)
            val iso = fmt.format(c.time)
            val row = activityMap[iso]
            list += (row?.minutesStudied ?: 0) + (row?.cardsReviewed ?: 0)
        }
        list
    }

    val forecastBuckets = remember(flashcards) {
        PolyglotExtrasStore.computeForecastBuckets(
            nextReviewTimestamps = flashcards.map { it.nextReviewAt },
            nowMs = System.currentTimeMillis(),
            days = 30,
        )
    }

    val emptyCellColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Heatmap & Review Forecast",
            subtitle = "Anki-style retention analytics · ${rank.title}",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard("Streak", "$streakDays d", primaryColor, Modifier.weight(1f))
                    AnalyticsStatCard("Retention", "$retentionPct%", tertiaryColor, Modifier.weight(1f))
                    AnalyticsStatCard("Mature", "$maturedCount", Color(0xFF10B981), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard("Study Time", "$totalMinutes m", primaryColor, Modifier.weight(1f))
                    AnalyticsStatCard("Cards Done", "$totalCardsReviewed", tertiaryColor, Modifier.weight(1f))
                    AnalyticsStatCard("Total XP", "$totalXp", Color(0xFFD97706), Modifier.weight(1f))
                }
            }

            item { SectionHeading("12-Week Study Heatmap") }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth().testTag("analytics_heatmap_card")) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                            val cols = 12
                            val rows = 7
                            val gap = 4.dp.toPx()
                            val cellW = (size.width - gap * (cols - 1)) / cols
                            val cellH = (size.height - gap * (rows - 1)) / rows
                            val side = minOf(cellW, cellH)
                            val startX = (size.width - (side * cols + gap * (cols - 1))) / 2f

                            for (c in 0 until cols) {
                                for (r in 0 until rows) {
                                    val idx = c * rows + r
                                    val v = heatmapValues.getOrElse(idx) { 0 }
                                    val col = when {
                                        v <= 0 -> emptyCellColor
                                        v < 8 -> primaryColor.copy(alpha = 0.28f)
                                        v < 20 -> primaryColor.copy(alpha = 0.55f)
                                        v < 40 -> primaryColor.copy(alpha = 0.80f)
                                        else -> primaryColor
                                    }
                                    drawRoundRect(
                                        color = col,
                                        topLeft = Offset(startX + c * (side + gap), r * (side + gap)),
                                        size = Size(side, side),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(com.example.core.tr("12 weeks ago"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(com.example.core.tr("Less → More"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(com.example.core.tr("Today"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { SectionHeading("30-Day Due-Cards Forecast") }
            item {
                val maxBucket = (forecastBuckets.maxOrNull() ?: 1).coerceAtLeast(1)
                EditorialCard(modifier = Modifier.fillMaxWidth().testTag("analytics_forecast_card")) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            com.example.core.trf("Due today: {1} cards · Peak day: {2} cards", forecastBuckets.firstOrNull() ?: 0, maxBucket),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                            val count = forecastBuckets.size
                            val gap = 2.dp.toPx()
                            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                            forecastBuckets.forEachIndexed { i, value ->
                                val ratio = value.toFloat() / maxBucket.toFloat()
                                val barH = (size.height * ratio).coerceAtLeast(if (value > 0) 6.dp.toPx() else 2.dp.toPx())
                                val col = if (i == 0) tertiaryColor else primaryColor.copy(alpha = 0.78f)
                                drawRoundRect(
                                    color = if (value == 0) emptyCellColor else col,
                                    topLeft = Offset(i * (barW + gap), size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(com.example.core.tr("Today"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(com.example.core.tr("+15 days"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(com.example.core.tr("+30 days"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun AnalyticsStatCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
