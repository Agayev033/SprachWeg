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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class IdiomItem(val phrase: String, val literal: String, val meaning: String)

private val idiomsBank = listOf(
    IdiomItem("Daumen drücken", "To press thumbs", "Fingers crossed / wish good luck"),
    IdiomItem("Ich verstehe nur Bahnhof", "I only understand train station", "It's all Greek to me"),
    IdiomItem("Tomaten auf den Augen haben", "To have tomatoes on your eyes", "To miss something right in front of you"),
    IdiomItem("Schwein haben", "To have a pig", "To be unexpectedly lucky"),
    IdiomItem("Zwei Fliegen mit einer Klappe schlagen", "Hit two flies with one swatter", "Kill two birds with one stone"),
    IdiomItem("Das ist mir Wurst", "That is sausage to me", "I don't care at all"),
    IdiomItem("Alles in Butter", "Everything in butter", "All good / everything is fine"),
    IdiomItem("Die Kirche im Dorf lassen", "Leave the church in the village", "Don't exaggerate / keep perspective"),
)

@Composable
fun IdiomsScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Idioms (Redewendungen)", "Literal meaning vs. real everyday sense", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(idiomsBank, key = { it.phrase }) { item ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.phrase, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(com.example.core.trf("Lit: {1}", item.literal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(com.example.core.trf("Means: {1}", item.meaning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onSpeak(item.phrase) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak idiom")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
