package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.ListeningReadingEntity
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.GenderBadge
import com.example.ui.components.SubScreenHeader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListeningReadingScreen(
    items: List<ListeningReadingEntity>,
    vocab: List<VocabEntry>,
    settings: UserSettings,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onCompleteItem: (String, Int) -> Unit,
    onAddFlashcard: (VocabEntry) -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    var kindFilter by remember { mutableStateOf("all") }
    var activeItem by remember { mutableStateOf<ListeningReadingEntity?>(items.firstOrNull()) }
    var showTranscript by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(false) }
    var selectedSpeed by remember { mutableStateOf(1.0f) }
    var dictationInput by remember { mutableStateOf("") }
    var dictationResult by remember { mutableStateOf<String?>(null) }
    var quizChoice by remember { mutableIntStateOf(-1) }
    var tappedWord by remember { mutableStateOf<String?>(null) }
    var lookupMatch by remember { mutableStateOf<VocabEntry?>(null) }

    val filtered = remember(items, kindFilter) {
        if (kindFilter == "all") items else items.filter { it.kind == kindFilter }
    }

    if (tappedWord != null) {
        AlertDialog(
            onDismissRequest = { tappedWord = null; lookupMatch = null },
            title = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lookupMatch?.let { GenderBadge(it.article) }
                    Text(lookupMatch?.german ?: tappedWord.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                }
            },
            text = {
                val m = lookupMatch
                if (m != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${m.ipa}  •  ${m.wordClass}${if (m.plural.isNotBlank()) "  •  pl. ${m.plural}" else ""}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("EN: ${m.meaningEn}\nAZ: ${m.meaningAz}\nTR: ${m.meaningTr}", style = MaterialTheme.typography.bodyMedium)
                        Text(m.exampleDe, style = MaterialTheme.typography.titleSmall)
                        AudioChipButton("Hear word", onClick = { onSpeak(if (m.article.isNotBlank()) "${m.article} ${m.german}" else m.german, 0.9f) })
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            pickLocalized(support, "This word isn't in your offline starter glossary yet. Tap Hear to practice its pronunciation.", "Bu söz hələ oflayn lüğətdə yoxdur. Tələffüzünü dinləmək üçün düyməyə toxunun.", "Bu kelime çevrimdışı sözlükte henüz yok. Telaffuzunu duymak için dokunun.")
                        )
                        AudioChipButton("${strings.hearLabel} '$tappedWord'", onClick = { onSpeak(tappedWord.orEmpty(), 0.85f) })
                    }
                }
            },
            confirmButton = {
                if (lookupMatch != null) {
                    TextButton(onClick = {
                        onAddFlashcard(lookupMatch!!)
                        tappedWord = null; lookupMatch = null
                    }) { Text(pickLocalized(support, "Add to flashcards", "Kartlara əlavə et", "Kartlara ekle")) }
                } else {
                    TextButton(onClick = { tappedWord = null }) { Text(pickLocalized(support, "Close", "Bağla", "Kapat")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { tappedWord = null; lookupMatch = null }) { Text(pickLocalized(support, "Close", "Bağla", "Kapat")) }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.listeningReadingTitle,
            subtitle = pickLocalized(support, "Tap any German word for instant lookup", "Tərcümə üçün istənilən alman sözünə toxun", "Anında sözlük için herhangi bir Almanca kelimeye dokun"),
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kindFilter == "all", onClick = { kindFilter = "all" }, label = { Text(strings.allLabel) })
                    FilterChip(selected = kindFilter == "listening", onClick = { kindFilter = "listening" }, label = { Text(CourseLocalization.mediaKindLabel("listening", support)) })
                    FilterChip(selected = kindFilter == "reading", onClick = { kindFilter = "reading" }, label = { Text(CourseLocalization.mediaKindLabel("reading", support)) })
                }
            }
            items(filtered, key = { it.id }) { item ->
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (activeItem?.id == item.id) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                    onClick = {
                        activeItem = item
                        quizChoice = -1
                        dictationInput = ""
                        dictationResult = null
                    },
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CefrBadge(item.cefrLevel)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.titleDe, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${CourseLocalization.mediaKindLabel(item.kind, support)} · ${pickLocalized(support, item.titleEn, item.titleAz, item.titleTr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.isCompleted) {
                            Text("${item.bestScore}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }

            activeItem?.let { current ->
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(current.titleDe, style = MaterialTheme.typography.headlineMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.65f, 0.85f, 1.0f, 1.2f).forEach { spd ->
                                    FilterChip(
                                        selected = selectedSpeed == spd,
                                        onClick = { selectedSpeed = spd },
                                        label = { Text("${spd}x") },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AudioChipButton(strings.playAudio, onClick = { onSpeak(current.transcriptDe, selectedSpeed) })
                                FilterChip(selected = showTranscript, onClick = { showTranscript = !showTranscript }, label = { Text(pickLocalized(support, "Subtitles", "Altyazı", "Altyazı")) })
                                FilterChip(selected = showTranslation, onClick = { showTranslation = !showTranslation }, label = { Text(support.shortCode) })
                            }
                            if (showTranscript) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    current.transcriptDe.split(" ").forEach { rawWord ->
                                        val clean = rawWord.trim('.', ',', '!', '?', ':', ';', '"')
                                        Text(
                                            text = rawWord,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable {
                                                    tappedWord = clean
                                                    lookupMatch = vocab.firstOrNull {
                                                        it.german.equals(clean, ignoreCase = true)
                                                    }
                                                }
                                                .padding(horizontal = 2.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            if (showTranslation) {
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        pickLocalized(support, current.translationEn, current.translationAz, current.translationTr),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    val localizedMediaQuiz = remember(current.id, support) {
                        CourseLocalization.mediaQuiz(current, support)
                    }
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(pickLocalized(support, "Comprehension check", "Anlama yoxlaması", "Anlama kontrolü"), style = MaterialTheme.typography.titleMedium)
                            Text(localizedMediaQuiz.question, style = MaterialTheme.typography.bodyLarge)
                            localizedMediaQuiz.options.forEachIndexed { idx, opt ->
                                Surface(
                                    onClick = {
                                        quizChoice = idx
                                        onCompleteItem(current.id, if (idx == current.correctIndex) 100 else 50)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        quizChoice == idx && idx == current.correctIndex -> MaterialTheme.colorScheme.tertiaryContainer
                                        quizChoice == idx -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(opt, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }
                    }
                }
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(pickLocalized(support, "Dictation drill", "Diktə məşqi", "Dikte alıştırması"), style = MaterialTheme.typography.titleMedium)
                            AudioChipButton(pickLocalized(support, "Play dictation sentence", "Diktə cümləsini dinlə", "Dikte cümlesini dinle"), onClick = { onSpeak(current.dictationSentence, 0.8f) })
                            OutlinedTextField(
                                value = dictationInput,
                                onValueChange = { dictationInput = it },
                                label = { Text(pickLocalized(support, "Type what you heard", "Eşitdiyinizi yazın", "Duyduğunuzu yazın")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(onClick = {
                                val ok = dictationInput.trim().equals(current.dictationSentence.trim(), ignoreCase = true)
                                dictationResult = if (ok) strings.correctLabel else "${strings.tryAgainLabel}: ${current.dictationSentence}"
                            }) { Text(strings.checkAnswer) }
                            dictationResult?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
