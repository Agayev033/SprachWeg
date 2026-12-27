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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class FalseFriendItem(
    val id: String,
    val germanTrap: String,
    val realMeaning: String,
    val trueGermanForLookalike: String,
    val exampleDe: String,
)

private val falseFriendsBank = listOf(
    FalseFriendItem("ff_1", "bekommen ≠ become", "to receive / get", "become = werden", "Ich bekomme morgen ein Paket."),
    FalseFriendItem("ff_2", "aktuell ≠ actually", "current / up-to-date", "actually = eigentlich", "Das ist die aktuelle Adresse."),
    FalseFriendItem("ff_3", "das Gift ≠ gift", "poison", "gift = das Geschenk", "Vorsicht, das ist Gift!"),
    FalseFriendItem("ff_4", "der Chef ≠ chef", "boss / manager", "chef = der Koch / die Köchin", "Mein Chef hat heute Zeit."),
    FalseFriendItem("ff_5", "das Handy ≠ handy", "mobile phone", "handy = praktisch / nützlich", "Wo liegt mein Handy?"),
    FalseFriendItem("ff_6", "kennen vs. wissen", "kennen = know person/place", "wissen = know a fact", "Ich kenne Berlin, aber ich weiß nicht den Weg."),
    FalseFriendItem("ff_7", "wenn vs. als vs. wann", "wenn = if / whenever", "als = once in past · wann = question", "Als ich Kind war… / Wann kommst du?"),
    FalseFriendItem("ff_8", "nach vs. zu", "nach = cities/countries/home", "zu = people/places/shops", "Ich fahre nach Wien und gehe zum Arzt."),
    FalseFriendItem("ff_9", "die Rente ≠ rent", "pension / retirement", "rent = die Miete", "Er geht nächstes Jahr in Rente."),
    FalseFriendItem("ff_10", "bald ≠ bald", "soon", "bald (no hair) = kahl / Glatze", "Bis bald!"),
)

@Composable
fun FalseFriendsScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "False Friends & Traps",
            subtitle = "Avoid the 10 most common German lookalike mistakes",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(falseFriendsBank, key = { it.id }) { item ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    item.germanTrap,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFEF4444),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text(com.example.core.trf("Actually means: {1}", item.realMeaning), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(com.example.core.trf("Use instead: {1}", item.trueGermanForLookalike), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("\"${item.exampleDe}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(item.exampleDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear example", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
