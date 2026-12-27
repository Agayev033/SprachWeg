package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.CustomDeckCard
import com.example.data.extras.CustomFlashcardDeck
import com.example.data.extras.LearnerExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

@Composable
fun CustomDecksScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val prefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var decks by remember { mutableStateOf(LearnerExtrasStore.loadDecks(prefs)) }
    var activeDeckId by remember { mutableStateOf<String?>(null) }
    var studyMode by remember { mutableStateOf(false) }
    var studyIdx by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }

    var showNewDeck by remember { mutableStateOf(false) }
    var newDeckName by remember { mutableStateOf("") }
    var showAddCard by remember { mutableStateOf(false) }
    var cardArticle by remember { mutableStateOf("") }
    var cardGerman by remember { mutableStateOf("") }
    var cardMeaning by remember { mutableStateOf("") }
    var cardExample by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val activeDeck = decks.firstOrNull { it.id == activeDeckId }

    fun persist(next: List<CustomFlashcardDeck>) {
        decks = next
        LearnerExtrasStore.saveDecks(prefs, next)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        val deck = activeDeck ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(LearnerExtrasStore.exportDeckToCsv(deck))
                }
            }.onSuccess { statusMsg = "Exported ${deck.cards.size} cards to CSV." }
                .onFailure { statusMsg = "CSV export failed: ${it.localizedMessage}" }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val deck = activeDeck ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val imported = LearnerExtrasStore.parseCsvToCards(raw)
                persist(decks.map { if (it.id == deck.id) it.copy(cards = it.cards + imported) else it })
                statusMsg = "Imported ${imported.size} cards into '${deck.name}'."
            }.onFailure { statusMsg = "CSV import failed: ${it.localizedMessage}" }
        }
    }

    if (showNewDeck) {
        AlertDialog(
            onDismissRequest = { showNewDeck = false },
            title = { Text(com.example.core.tr("Create Custom Deck")) },
            text = { OutlinedTextField(value = newDeckName, onValueChange = { newDeckName = it }, label = { Text(com.example.core.tr("Deck name (e.g. Medical German)")) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    if (newDeckName.isNotBlank()) {
                        val created = CustomFlashcardDeck("deck_${System.currentTimeMillis()}", newDeckName.trim(), "Custom cards", emptyList())
                        persist(decks + created)
                        newDeckName = ""
                        showNewDeck = false
                    }
                }) { Text(com.example.core.tr("Create")) }
            },
            dismissButton = { TextButton(onClick = { showNewDeck = false }) { Text(com.example.core.tr("Cancel")) } },
        )
    }

    if (showAddCard && activeDeck != null) {
        AlertDialog(
            onDismissRequest = { showAddCard = false },
            title = { Text(com.example.core.tr("Add Card")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cardArticle, onValueChange = { cardArticle = it }, label = { Text(com.example.core.tr("Article (der/die/das, optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cardGerman, onValueChange = { cardGerman = it }, label = { Text(com.example.core.tr("German word or phrase")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cardMeaning, onValueChange = { cardMeaning = it }, label = { Text(com.example.core.tr("Meaning")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cardExample, onValueChange = { cardExample = it }, label = { Text(com.example.core.tr("Example sentence (optional)")) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (cardGerman.isNotBlank() && cardMeaning.isNotBlank()) {
                        val c = CustomDeckCard("c_${System.currentTimeMillis()}", cardGerman.trim(), cardArticle.trim(), cardMeaning.trim(), cardExample.trim())
                        persist(decks.map { if (it.id == activeDeck.id) it.copy(cards = it.cards + c) else it })
                        cardArticle = ""; cardGerman = ""; cardMeaning = ""; cardExample = ""
                        showAddCard = false
                    }
                }) { Text(com.example.core.tr("Save Card")) }
            },
            dismissButton = { TextButton(onClick = { showAddCard = false }) { Text(com.example.core.tr("Cancel")) } },
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = activeDeck?.name ?: "Custom Flashcard Decks",
            subtitle = statusMsg ?: if (activeDeck != null) "${activeDeck.cards.size} cards · CSV import/export" else "Build your own decks & share CSV files",
            onBack = {
                when {
                    studyMode -> studyMode = false
                    activeDeck != null -> activeDeckId = null
                    else -> onBack()
                }
            },
        )

        if (activeDeck != null && studyMode && activeDeck.cards.isNotEmpty()) {
            val card = activeDeck.cards[studyIdx % activeDeck.cards.size]
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(com.example.core.trf("Card {1} / {2}", (studyIdx % activeDeck.cards.size) + 1, activeDeck.cards.size), style = MaterialTheme.typography.labelLarge)
                EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = { flipped = !flipped }) {
                    Column(modifier = Modifier.padding(28.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (card.article.isNotBlank()) "${card.article} ${card.german}" else card.german,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (flipped) {
                            Text(card.meaning, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            if (card.exampleDe.isNotBlank()) {
                                Text(card.exampleDe, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Text(com.example.core.tr("Tap card to flip"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSpeak(card.german, 0.9f) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(com.example.core.tr("Listen"))
                    }
                    Button(onClick = { studyIdx++; flipped = false }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(com.example.core.tr("Next Card →"))
                    }
                }
            }
            return@Column
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (activeDeck == null) {
                item {
                    Button(onClick = { showNewDeck = true }, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("custom_deck_new_btn")) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(com.example.core.tr("New Custom Deck"))
                    }
                }
                if (decks.isEmpty()) {
                    item {
                        Text(com.example.core.tr("No custom decks yet. Create one for work, travel, exams, or personal vocabulary."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(decks, key = { it.id }) { deck ->
                        EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = { activeDeckId = deck.id }) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(deck.name, style = MaterialTheme.typography.titleMedium)
                                    Text(com.example.core.trf("{1} cards", deck.cards.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { persist(decks.filterNot { it.id == deck.id }) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete deck")
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showAddCard = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.tr("Add Card"))
                        }
                        if (activeDeck.cards.isNotEmpty()) {
                            OutlinedButton(onClick = { studyIdx = 0; flipped = false; studyMode = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text(com.example.core.tr("Flip Study"))
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { importCsvLauncher.launch(arrayOf("text/*", "*/*")) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.tr("Import CSV"))
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("${activeDeck.name.replace(" ", "_")}.csv") },
                            enabled = activeDeck.cards.isNotEmpty(),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.tr("Export CSV"))
                        }
                    }
                }
                items(activeDeck.cards, key = { it.id }) { c ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (c.article.isNotBlank()) "${c.article} ${c.german}" else c.german, style = MaterialTheme.typography.titleSmall)
                                Text(c.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (c.exampleDe.isNotBlank()) Text(c.exampleDe, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onSpeak(c.german, 0.9f) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen")
                            }
                            IconButton(onClick = {
                                persist(decks.map { if (it.id == activeDeck.id) it.copy(cards = it.cards.filterNot { x -> x.id == c.id }) else it })
                            }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete card")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
