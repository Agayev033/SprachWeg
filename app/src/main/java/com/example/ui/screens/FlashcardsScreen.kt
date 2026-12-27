package com.example.ui.screens

import com.example.core.tr
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.FlashcardEntity
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.domain.sm2.ReviewRating
import com.example.domain.sm2.Sm2Scheduler
import com.example.ui.components.AudioChipButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenderBadge
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.launch

@Composable
fun FlashcardsScreen(
    allCards: List<FlashcardEntity>,
    allVocab: List<VocabEntry> = emptyList(),
    settings: UserSettings,
    onBack: () -> Unit,
    onRate: (FlashcardEntity, ReviewRating) -> Unit,
    onSpeak: (String) -> Unit,
    onImportAnki: (Uri, String) -> Unit = { _, _ -> },
    buildAnkiExportTsv: suspend () -> String = { "" },
    onOpenDeckDownloads: () -> Unit = {},
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val support = com.example.core.LocalSupportLanguage.current
    var mode by remember { mutableStateOf("all") }
    var revealed by remember { mutableStateOf(false) }
    var reviewedInSession by remember { mutableIntStateOf(0) }

    val importAnkiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "deck.txt"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
            onImportAnki(uri, displayName)
        }
    }

    val exportAnkiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/tab-separated-values")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val tsv = buildAnkiExportTsv()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(tsv.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    val dueCards = remember(allCards, mode) {
        val now = System.currentTimeMillis()
        allCards.filter { card ->
            val modeOk = when (mode) {
                "all" -> true
                "anki" -> card.id.startsWith("anki_")
                "decks" -> card.id.startsWith("deck_")
                else -> card.cardType == mode
            }
            modeOk && card.nextReviewAt <= now
        }
    }
    val ankiCount = remember(allCards) { allCards.count { it.id.startsWith("anki_") } }
    val deckCardCount = remember(allCards) { allCards.count { it.id.startsWith("deck_") } }
    val current = dueCards.firstOrNull()
    val vocabById = remember(allVocab) { allVocab.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.flashcardsTitle,
            subtitle = "${dueCards.size} ${strings.cardsLabel} • $reviewedInSession ${strings.completedLabel.lowercase()}",
            onBack = onBack,
        )

        // Anki import/export + Download Decks action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenDeckDownloads,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("flashcards_download_decks_btn"),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Get Decks"), maxLines = 1)
            }
            OutlinedButton(
                onClick = { importAnkiLauncher.launch(arrayOf("*/*")) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("anki_import_btn"),
            ) {
                Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Import Anki"), maxLines = 1)
            }
            OutlinedButton(
                onClick = { exportAnkiLauncher.launch("sprachweg_anki_deck.txt") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("anki_export_btn"),
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Export TSV"), maxLines = 1)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "all" to strings.cardModeAllDue,
                "decks" to "Decks ($deckCardCount)",
                "anki" to "Anki ($ankiCount)",
                "de_to_support" to "DE → ${support.shortCode}",
                "reverse" to strings.cardModeReverse,
                "article" to strings.cardModeArticles,
                "verb" to strings.cardModeVerbs,
            ).forEach { (key, label) ->
                FilterChip(
                    selected = mode == key,
                    onClick = { mode = key; revealed = false },
                    label = { Text(label) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (current == null) {
            EmptyStatePanel(
                icon = Icons.Filled.Style,
                title = strings.flashcardsCaughtUpTitle,
                subtitle = when (mode) {
                    "anki" -> "Tap 'Import Anki' above to load a .txt, .tsv, .csv, or legacy .apkg deck."
                    "decks" -> "Tap 'Get Decks' above to install Goethe, telc/DTZ, ÖSD & TestDaF flashcard decks."
                    else -> strings.flashcardsCaughtUpBody
                },
            )
        } else {
            AnimatedContent(
                targetState = Pair(current.id, revealed),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                label = "flashcard_flip",
            ) { (_, isRevealed) ->
                EditorialCard(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("flashcard_main_surface"),
                    onClick = { revealed = !revealed },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CefrBadge(current.cefrLevel)
                            if (current.id.startsWith("anki_")) CefrBadge("Anki")
                            if (isRevealed && current.article.isNotBlank()) GenderBadge(current.article)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = current.promptHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        val localizedFront = if (current.cardType == "reverse") {
                            vocabById[current.vocabId]?.let { v ->
                                pickLocalized(support, v.meaningEn, v.meaningAz, v.meaningTr)
                            } ?: current.frontText
                        } else {
                            current.frontText
                        }
                        Text(
                            text = localizedFront,
                            style = MaterialTheme.typography.displayLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(12.dp))
                        if (current.cardType != "reverse") {
                            AudioChipButton(strings.playAudio, onClick = { onSpeak(current.frontText.replace("___", "")) })
                        }

                        if (!isRevealed) {
                            Spacer(Modifier.height(28.dp))
                            Text(
                                strings.tapToReveal,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Spacer(Modifier.height(20.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = when (support) {
                                            SupportLanguage.EN -> current.backEn
                                            SupportLanguage.AZ -> current.backAz
                                            SupportLanguage.TR -> current.backTr
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (current.ipa.isNotBlank()) {
                                        Text(current.ipa, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (current.backEn != current.backAz || current.backEn != current.backTr) {
                                        Text(
                                            "EN: ${current.backEn}  •  AZ: ${current.backAz}  •  TR: ${current.backTr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    if (current.exampleDe.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(current.exampleDe, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                                        val exLoc = pickLocalized(support, current.exampleEn, current.exampleAz, current.exampleTr)
                                        if (exLoc.isNotBlank()) {
                                            Text(
                                                exLoc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (revealed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val items = listOf(
                        Triple(ReviewRating.AGAIN, strings.ratingAgain, MaterialTheme.colorScheme.error),
                        Triple(ReviewRating.HARD, strings.ratingHard, MaterialTheme.colorScheme.secondary),
                        Triple(ReviewRating.GOOD, strings.ratingGood, MaterialTheme.colorScheme.primary),
                        Triple(ReviewRating.EASY, strings.ratingEasy, MaterialTheme.colorScheme.tertiary),
                    )
                    items.forEach { (rating, label, color) ->
                        Button(
                            onClick = {
                                onRate(current, rating)
                                reviewedInSession++
                                revealed = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = color),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("flashcard_rate_${rating.key}"),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    Sm2Scheduler.previewLabel(current, rating),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { revealed = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .height(52.dp),
                ) {
                    Text(strings.tapToReveal)
                }
            }
        }
    }
}
