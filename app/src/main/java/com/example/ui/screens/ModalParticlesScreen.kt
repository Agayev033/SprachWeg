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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class ModalParticleGuide(
    val particle: String,
    val vibe: String,
    val plainSentence: String,
    val naturalSentence: String,
    val nuanceEn: String,
)

private val modalParticlesBank = listOf(
    ModalParticleGuide("mal", "Softens requests (makes them friendly, not bossy)", "Komm her!", "Komm mal kurz her!", "'Just / quick' — turns a blunt command into a warm request."),
    ModalParticleGuide("doch", "Shared knowledge or gentle encouragement", "Das weißt du.", "Das weißt du doch!", "'Come on / after all' — reminds warmly or softens an invitation (Setz dich doch!)."),
    ModalParticleGuide("halt / eben", "Calm acceptance of something unchangeable", "Das ist so.", "Das ist halt so.", "'Just how it is / simply' — halt is slightly warmer (South/everyday), eben slightly crisper."),
    ModalParticleGuide("ja", "Warm surprise or shared obvious fact", "Du bist früh hier!", "Du bist ja schon da!", "'Oh, you're already here!' — expresses pleasant surprise."),
    ModalParticleGuide("schon", "Reassurance or mild concession", "Das klappt.", "Das wird schon klappen.", "'That'll work out fine' — calms worries."),
    ModalParticleGuide("eigentlich", "Polite topic shift or genuine curiosity", "Woher kommst du?", "Woher kommst du eigentlich?", "'By the way / actually' — softens personal questions."),
    ModalParticleGuide("bloß / nur", "Heartfelt wish or mild warning", "Wie spät ist es?", "Wie spät ist es bloß?", "'Goodness, what time is it?' — adds emotional emphasis."),
)

@Composable
fun ModalParticlesScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Modal Particles Lab", "Sound warm & natural: mal, doch, halt, ja, eigentlich", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(modalParticlesBank, key = { it.particle }) { p ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(p.particle, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(p.vibe, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(com.example.core.trf("Blunt: {1}", p.plainSentence), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        com.example.core.trf("Natural: {1}", p.naturalSentence),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onSpeak(p.naturalSentence) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear natural German")
                                    }
                                }
                            }
                        }
                        Text(p.nuanceEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
