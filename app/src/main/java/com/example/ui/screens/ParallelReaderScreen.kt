package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

private data class ParallelLine(
    val de: String,
    val en: String,
    val az: String,
    val tr: String,
)

private data class ParallelStory(
    val id: String,
    val level: String,
    val title: String,
    val lines: List<ParallelLine>,
)

private val parallelStories = listOf(
    ParallelStory(
        id = "par_park",
        level = "A1",
        title = "Sonntag im Park",
        lines = listOf(
            ParallelLine("Heute ist Sonntag und die Sonne scheint.", "Today is Sunday and the sun is shining.", "Bu gün bazar günüdür və günəş parlayır.", "Bugün Pazar ve güneş parlıyor."),
            ParallelLine("Lukas geht mit seinem Hund in den Park.", "Lukas goes to the park with his dog.", "Lukas iti ilə parka gedir.", "Lukas köpeğiyle parka gidiyor."),
            ParallelLine("Viele Familien sitzen auf dem grünen Gras.", "Many families are sitting on the green grass.", "Bir çox ailə yaşıl otların üstündə oturur.", "Birçok aile yeşil çimenlerin üzerinde oturuyor."),
            ParallelLine("Sie kaufen zwei Eis und trinken kalten Apfelsaft.", "They buy two ice creams and drink cold apple juice.", "Onlar iki dondurma alır və soyuq alma şirəsi içirlər.", "İki dondurma alıyorlar ve soğuk elma suyu içiyorlar."),
            ParallelLine("Am Nachmittag spazieren alle zufrieden nach Hause.", "In the afternoon everyone walks home happily.", "Günortadan sonra hamı məmnuniyyətlə evə qayıdır.", "Öğleden sonra herkes mutlu bir şekilde eve yürüyor."),
        ),
    ),
    ParallelStory(
        id = "par_flat",
        level = "A2",
        title = "Die neue Wohnung",
        lines = listOf(
            ParallelLine("Anna zieht nächste Woche in eine größere Wohnung um.", "Anna is moving into a bigger apartment next week.", "Anna gələn həftə daha böyük mənzilə köçür.", "Anna gelecek hafta daha büyük bir daireye taşınıyor."),
            ParallelLine("Das Wohnzimmer hat drei helle Fenster zum Garten.", "The living room has three bright windows facing the garden.", "Qonaq otağının bağçaya baxan üç işıqlı pəncərəsi var.", "Oturma odasının bahçeye bakan üç aydınlık penceresi var."),
            ParallelLine("Leider muss sie noch die alte Küche streichen.", "Unfortunately she still has to paint the old kitchen.", "Təəssüf ki, o hələ köhnə mətbəxi rəngləməlidir.", "Ne yazık ki eski mutfağı hâlâ boyaması gerekiyor."),
            ParallelLine("Ihre Freunde helfen ihr am Samstag mit den Kartons.", "Her friends are helping her with the boxes on Saturday.", "Dostları şənbə günü qutularla ona kömək edirlər.", "Arkadaşları Cumartesi günü kolilerde ona yardım ediyor."),
            ParallelLine("Danach gibt es Pizza auf dem Balkon für alle.", "Afterwards there is pizza on the balcony for everyone.", "Sonra hamı üçün eyvanda pizza olacaq.", "Sonrasında herkes için balkonda pizza var."),
        ),
    ),
    ParallelStory(
        id = "par_bahn",
        level = "B1",
        title = "Verpasster Anschluss",
        lines = listOf(
            ParallelLine("Wegen einer Signalstörung hatte unser ICE zwanzig Minuten Verspätung.", "Because of a signal fault our ICE train was twenty minutes late.", "Siqnal nasazlığına görə ICE qatarımız iyirmi dəqiqə gecikdi.", "Bir sinyal arızası nedeniyle ICE trenimiz yirmi dakika gecikti."),
            ParallelLine("Ich befürchtete sofort, den Anschlusszug nach Hamburg zu verpassen.", "I immediately feared missing the connecting train to Hamburg.", "Dərhal Hamburqa gedən növbəti qatarı qaçıracağımdan qorxdum.", "Hemen Hamburg'a giden aktarma trenini kaçırmaktan korktum."),
            ParallelLine("Eine Schaffnerin empfahl mir eine ruhige Alternative über Hannover.", "A conductor recommended a calm alternative via Hanover.", "Bir konduktor mənə Hannover üzərindən rahat alternativ tövsiyə etdi.", "Bir kondüktör bana Hannover üzerinden sakin bir alternatif önerdi."),
            ParallelLine("Tatsächlich bekam ich dort sogar einen Fensterplatz im Ruhebereich.", "In fact I even got a window seat in the quiet zone there.", "Həqiqətən orada sakit zonada pəncərə kənarı yer tapdım.", "Hatta orada sessiz bölgede pencere kenarı bir koltuk buldum."),
            ParallelLine("Am Ende kam ich nur eine halbe Stunde später an.", "In the end I arrived only half an hour later.", "Sonda cəmi yarım saat gec çatdım.", "Sonunda sadece yarım saat geç vardım."),
        ),
    ),
)

@Composable
fun ParallelReaderScreen(
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    var selectedStory by remember { mutableStateOf(parallelStories.first()) }
    var activeLineIdx by remember { mutableIntStateOf(0) }
    var autoPlay by remember { mutableStateOf(false) }
    var showTranslation by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(0.95f) }

    LaunchedEffect(autoPlay, activeLineIdx, selectedStory.id, speechRate) {
        if (autoPlay) {
            val line = selectedStory.lines[activeLineIdx]
            onSpeak(line.de, speechRate)
            val waitMs = ((line.de.length * 70L) / speechRate.coerceAtLeast(0.6f)).toLong().coerceIn(2600L, 6800L)
            delay(waitMs)
            if (activeLineIdx < selectedStory.lines.lastIndex) {
                activeLineIdx += 1
            } else {
                autoPlay = false
                onRecordMinutes(2)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Parallel Reader",
            subtitle = "Beelinguapp-style side-by-side sync · ${supportLanguage.name}",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(parallelStories, key = { it.id }) { story ->
                        FilterChip(
                            selected = selectedStory.id == story.id,
                            onClick = { selectedStory = story; activeLineIdx = 0; autoPlay = false },
                            label = { Text("${story.level} · ${story.title}") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("parallel_story_${story.id}"),
                        )
                    }
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { autoPlay = !autoPlay },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("parallel_play_btn"),
                            ) {
                                Icon(
                                    if (autoPlay) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr(if (autoPlay) "Pause Karaoke" else "Play Sync"))
                            }
                            OutlinedButton(
                                onClick = { showTranslation = !showTranslation },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("parallel_toggle_tr_btn"),
                            ) {
                                Text(if (showTranslation) "Hide ${supportLanguage.name}" else "Show ${supportLanguage.name}")
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Speed ${String.format("%.2fx", speechRate)}", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = speechRate,
                                onValueChange = { speechRate = it },
                                valueRange = 0.65f..1.35f,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            itemsIndexed(selectedStory.lines) { idx, line ->
                val isCurrent = idx == activeLineIdx
                val translated = when (supportLanguage) {
                    SupportLanguage.AZ -> line.az
                    SupportLanguage.TR -> line.tr
                    else -> line.en
                }
                EditorialCard(
                    modifier = Modifier.fillMaxWidth().testTag("parallel_line_$idx"),
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f) else MaterialTheme.colorScheme.surface,
                    onClick = {
                        activeLineIdx = idx
                        onSpeak(line.de, speechRate)
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                line.de,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (showTranslation) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    translated,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Speak line",
                            tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
