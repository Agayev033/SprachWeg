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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.MnemonicNoteItem
import com.example.data.extras.MnemonicsStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

@Composable
fun MnemonicsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val prefs = remember(context) { MnemonicsStore.prefs(context) }
    var notes by remember { mutableStateOf(MnemonicsStore.loadAll(prefs)) }
    var word by remember { mutableStateOf("") }
    var article by remember { mutableStateOf("der") }
    var trick by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Memory Palace Notes", "Personal tricks & stories for tricky words", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text(com.example.core.tr("German word")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("mnemonic_word_input"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("der", "die", "das", "").forEach { art ->
                                FilterChip(
                                    selected = article == art,
                                    onClick = { article = art },
                                    label = { Text(art.ifBlank { "none" }) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                        OutlinedTextField(value = trick, onValueChange = { trick = it }, label = { Text(com.example.core.tr("Your memory story / visual trick")) }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("mnemonic_trick_input"))
                        Button(
                            onClick = {
                                val next = listOf(MnemonicNoteItem("mn_${System.currentTimeMillis()}", word.trim(), article, trick.trim())) + notes
                                notes = next
                                MnemonicsStore.saveAll(prefs, next)
                                word = ""
                                trick = ""
                            },
                            enabled = word.isNotBlank() && trick.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mnemonic_save_btn"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.height(0.dp))
                            Text(com.example.core.tr("Save Memory Note"))
                        }
                    }
                }
            }
            item { SectionHeading("Saved Tricks (${notes.size})") }
            items(notes, key = { it.id }) { n ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${n.article} ${n.germanWord}".trim(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(n.trickNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            val next = notes.filter { it.id != n.id }
                            notes = next
                            MnemonicsStore.saveAll(prefs, next)
                        }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete note")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
