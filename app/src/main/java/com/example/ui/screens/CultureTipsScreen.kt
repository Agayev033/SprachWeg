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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader
import java.util.Calendar

private data class CultureTipItem(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val keyPhraseDe: String,
    val keyPhraseMeaning: String,
    val etiquetteDo: String,
)

private val cultureTipsBank = listOf(
    CultureTipItem(
        id = "ct_pfand",
        category = "Daily Life",
        title = "Pfand Bottle Deposits",
        summary = "Most plastic bottles (0.25 €) and glass bottles (0.08–0.15 €) carry a deposit. Return them at supermarket reverse-vending machines (Pfandautomat) for a cash voucher.",
        keyPhraseDe = "Wo ist der Pfandautomat?",
        keyPhraseMeaning = "Where is the bottle return machine?",
        etiquetteDo = "Don't crush plastic bottles — the machine needs to scan the barcode.",
    ),
    CultureTipItem(
        id = "ct_ruhezeit",
        category = "Living",
        title = "Ruhezeit (Quiet Hours)",
        summary = "Between 22:00 and 06:00 on weekdays — and all day Sunday — keep music, vacuuming, and loud chores silent. Neighbors take quiet hours seriously.",
        keyPhraseDe = "Bitte achten Sie auf die Ruhezeit.",
        keyPhraseMeaning = "Please respect quiet hours.",
        etiquetteDo = "Avoid drilling, laundry spin cycles, or recycling glass bottles on Sundays.",
    ),
    CultureTipItem(
        id = "ct_siezen",
        category = "Social",
        title = "Siezen vs. Duzen",
        summary = "Use formal 'Sie' with strangers, officials, doctors, and older adults. Wait for the other person (usually older or senior) to offer 'das Du'.",
        keyPhraseDe = "Wir können uns gerne duzen.",
        keyPhraseMeaning = "We can happily use 'du' with each other.",
        etiquetteDo = "When in doubt, start with 'Sie' and 'Guten Tag'.",
    ),
    CultureTipItem(
        id = "ct_punctuality",
        category = "Social",
        title = "Pünktlichkeit (Punctuality)",
        summary = "Arriving 5 minutes early for appointments, work, or doctor visits is normal. For casual home dinners, arriving exactly on time or 5 minutes late works well.",
        keyPhraseDe = "Ich bin fünf Minuten zu spät, entschuldigung!",
        keyPhraseMeaning = "I'm five minutes late, sorry!",
        etiquetteDo = "Text or call immediately if public transit delays you even by 10 minutes.",
    ),
    CultureTipItem(
        id = "ct_bakery",
        category = "Daily Life",
        title = "Bakery Etiquette",
        summary = "Bread rolls (Brötchen) are a morning ritual. State quantity clearly and always say 'bitte' and 'danke', plus a cheerful 'Tschüss!' or 'Schönen Tag noch!' when leaving.",
        keyPhraseDe = "Ich hätte gern drei Brötchen, bitte.",
        keyPhraseMeaning = "I would like three bread rolls, please.",
        etiquetteDo = "Keep a small bag or coins handy; many bakeries prefer exact small change.",
    ),
    CultureTipItem(
        id = "ct_trash",
        category = "Living",
        title = "Mülltrennung (Recycling)",
        summary = "Germany sorts trash strictly: Gelbe Tonne (packaging/plastic), Papiertonne (paper), Biotonne (organic), Restmüll (residual), and street glass containers sorted by color.",
        keyPhraseDe = "In welche Tonne gehört das?",
        keyPhraseMeaning = "Which bin does this belong in?",
        etiquetteDo = "Rinse yogurt cups lightly and flatten cardboard boxes before binning.",
    ),
    CultureTipItem(
        id = "ct_cash",
        category = "Daily Life",
        title = "Cash vs. Card ('Nur Barzahlung')",
        summary = "Card acceptance has grown rapidly, yet small bakeries, kiosks, and neighborhood cafés still occasionally say 'Nur Barzahlung' or set a 10 € card minimum.",
        keyPhraseDe = "Kann ich mit Karte zahlen?",
        keyPhraseMeaning = "Can I pay by card?",
        etiquetteDo = "Carry 20–30 € in small notes and coins just in case.",
    ),
    CultureTipItem(
        id = "ct_sonntag",
        category = "Living",
        title = "Sonntagsruhe (Closed Sundays)",
        summary = "Regular supermarkets and retail shops are closed on Sundays. Only bakeries (morning), pharmacies on emergency duty, cafés, and major train-station supermarkets stay open.",
        keyPhraseDe = "Am Sonntag haben die Geschäfte zu.",
        keyPhraseMeaning = "Shops are closed on Sunday.",
        etiquetteDo = "Plan your weekly grocery run on Saturday before 18:00 to avoid long queues.",
    ),
    CultureTipItem(
        id = "ct_trinkgeld",
        category = "Dining",
        title = "Trinkgeld (Tipping)",
        summary = "In restaurants, rounding up 5–10% directly when paying is customary. State the TOTAL amount you want to pay rather than leaving coins silently on the table.",
        keyPhraseDe = "Stimmt so! / Machen wir 25 Euro.",
        keyPhraseMeaning = "Keep the change! / Let's make it 25 euros.",
        etiquetteDo = "Say 'Zusammen' (together) or 'Getrennt' (separately) when asking for the bill.",
    ),
    CultureTipItem(
        id = "ct_smalltalk",
        category = "Social",
        title = "Gesundheit & Honest Small Talk",
        summary = "When someone asks 'Wie geht's?', Germans often answer honestly rather than just 'great'. And after a sneeze, saying 'Gesundheit!' is warm and expected.",
        keyPhraseDe = "Gesundheit! Alles gut bei dir?",
        keyPhraseMeaning = "Bless you! All good with you?",
        etiquetteDo = "Keep eye contact during 'Prost!' toasts — avoiding it is playfully frowned upon.",
    ),
)

private val cultureCategories = listOf("All", "Daily Life", "Social", "Living", "Dining")

@Composable
fun CultureTipsScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onSavePhrase: (german: String, meaning: String, example: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedCategory by remember { mutableStateOf("All") }
    var savedToast by remember { mutableStateOf<String?>(null) }

    val tipOfDay = remember {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        cultureTipsBank[day % cultureTipsBank.size]
    }
    val filteredTips = remember(selectedCategory) {
        if (selectedCategory == "All") cultureTipsBank
        else cultureTipsBank.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Culture & Etiquette",
            subtitle = "Real-world German customs & Tip of the Day",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth().testTag("culture_tip_of_day_card"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(com.example.core.trf("TIP OF THE DAY · {1}", tipOfDay.category.uppercase()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(com.example.core.tr(tipOfDay.title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(tipOfDay.summary, style = MaterialTheme.typography.bodyMedium)
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tipOfDay.keyPhraseDe, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(tipOfDay.keyPhraseMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onSpeak(tipOfDay.keyPhraseDe) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak phrase")
                                }
                            }
                        }
                    }
                }
            }

            if (savedToast != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(savedToast.orEmpty(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cultureCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("culture_cat_$cat"),
                        )
                    }
                }
            }

            item { SectionHeading("Field Guide (${filteredTips.size})") }

            items(filteredTips, key = { it.id }) { tip ->
                EditorialCard(modifier = Modifier.fillMaxWidth().testTag("culture_card_${tip.id}")) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Public, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Text(tip.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Text(com.example.core.tr(tip.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(tip.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            com.example.core.trf("Pro tip: {1}", tip.etiquetteDo),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tip.keyPhraseDe, style = MaterialTheme.typography.labelLarge)
                                    Text(tip.keyPhraseMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onSpeak(tip.keyPhraseDe) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear phrase")
                                }
                            }
                        }
                        AssistChip(
                            onClick = {
                                onSavePhrase(tip.keyPhraseDe, tip.keyPhraseMeaning, tip.summary)
                                savedToast = "Saved \"${tip.keyPhraseDe}\" to your flashcards"
                            },
                            label = { Text(com.example.core.tr("Save phrase to flashcards")) },
                            leadingIcon = { Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("culture_save_${tip.id}"),
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
