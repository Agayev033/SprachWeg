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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerGamificationStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader

private data class LetterTemplateSpec(
    val id: String,
    val title: String,
    val subject: String,
    val greeting: String,
    val bodyTemplate: String,
    val closing: String,
    val tip: String,
)

private val letterTemplatesBank = listOf(
    LetterTemplateSpec(
        id = "lt_cancel",
        title = "Kündigung (Cancel)",
        subject = "Kündigung meines Vertrags (Kundennummer: {REF})",
        greeting = "Sehr geehrte Damen und Herren,",
        bodyTemplate = "hiermit kündige ich meinen Vertrag mit der Nummer {REF} fristgerecht zum nächstmöglichen Zeitpunkt.\n\nBitte bestätigen Sie mir den Erhalt dieser Kündigung sowie das genaue Vertragsende schriftlich.\n\n{EXTRA}",
        closing = "Mit freundlichen Grüßen\n{NAME}",
        tip = "Always ask for 'schriftliche Bestätigung' (written confirmation) when canceling contracts in Germany.",
    ),
    LetterTemplateSpec(
        id = "lt_sick",
        title = "Krankmeldung (Sick Note)",
        subject = "Krankmeldung für heute",
        greeting = "Liebe Kolleginnen und Kollegen,",
        bodyTemplate = "leider bin ich heute krankheitsbedingt nicht arbeitsfähig und kann nicht ins Büro kommen.\n\nIch werde heute einen Arzt aufsuchen und die ärztliche Bescheinigung schnellstmöglich nachreichen.\n\n{EXTRA}",
        closing = "Viele Grüße\n{NAME}",
        tip = "Inform your employer before work starts on day one; mention 'Arbeitsunfähigkeitsbescheinigung' if absent longer.",
    ),
    LetterTemplateSpec(
        id = "lt_landlord",
        title = "Landlord Repair",
        subject = "Mängelmeldung – Wohnung {REF}",
        greeting = "Sehr geehrte(r) Vermieter/in,",
        bodyTemplate = "in meiner Wohnung ({REF}) ist leider ein Defekt aufgetreten.\n\n{EXTRA}\n\nIch bitte Sie freundlich, einen Termin zur Besichtigung und Reparatur zu vereinbaren.",
        closing = "Mit freundlichen Grüßen\n{NAME}",
        tip = "Describe the issue factually and attach a date/reference so repair deadlines are clear.",
    ),
    LetterTemplateSpec(
        id = "lt_doctor",
        title = "Doctor Appointment",
        subject = "Terminanfrage",
        greeting = "Sehr geehrtes Praxisteam,",
        bodyTemplate = "ich möchte gerne einen Termin vereinbaren.\n\nMein Anliegen: {EXTRA}\n\nVersicherungsnummer: {REF}. Ich bin vormittags flexibel erreichbar.",
        closing = "Vielen Dank und freundliche Grüße\n{NAME}",
        tip = "Mention 'Krankenkasse' (public vs. private) and preferred mornings or afternoons for faster replies.",
    ),
)

@Composable
fun LetterBuilderScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val gPrefs = remember(context) { LearnerGamificationStore.prefs(context) }

    var activeTemplate by remember { mutableStateOf(letterTemplatesBank.first()) }
    var senderName by remember { mutableStateOf("Alex Müller") }
    var reference by remember { mutableStateOf("123456") }
    var extraDetail by remember { mutableStateOf("Vielen Dank für Ihre schnelle Bearbeitung.") }
    var copiedMsg by remember { mutableStateOf(false) }

    val assembled = remember(activeTemplate, senderName, reference, extraDetail) {
        val subj = activeTemplate.subject.replace("{REF}", reference.ifBlank { "—" })
        val body = activeTemplate.bodyTemplate
            .replace("{REF}", reference.ifBlank { "—" })
            .replace("{EXTRA}", extraDetail.trim())
        val close = activeTemplate.closing.replace("{NAME}", senderName.ifBlank { "Ihr Name" })
        "Betreff: $subj\n\n${activeTemplate.greeting}\n\n$body\n\n$close"
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Official Letter Builder",
            subtitle = "Briefschreiben · Kündigung, Krankmeldung & more",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(letterTemplatesBank, key = { it.id }) { tpl ->
                        FilterChip(
                            selected = activeTemplate.id == tpl.id,
                            onClick = { activeTemplate = tpl; copiedMsg = false },
                            label = { Text(com.example.core.tr(tpl.title)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("letter_tpl_${tpl.id}"),
                        )
                    }
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = senderName,
                            onValueChange = { senderName = it; copiedMsg = false },
                            label = { Text(com.example.core.tr("Your name")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = reference,
                            onValueChange = { reference = it; copiedMsg = false },
                            label = { Text(com.example.core.tr("Customer ID / Address / Insurance #")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = extraDetail,
                            onValueChange = { extraDetail = it; copiedMsg = false },
                            label = { Text(com.example.core.tr("Specific note / reason")) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item { SectionHeading("Formatted German Letter") }
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(assembled, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            com.example.core.trf("Tip: {1}", activeTemplate.tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSpeak(assembled) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("letter_speak_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr("Listen"))
                            }
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(assembled))
                                    copiedMsg = true
                                    LearnerGamificationStore.awardActivityXp(gPrefs, 10)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("letter_copy_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(com.example.core.tr(if (copiedMsg) "Copied!" else "Copy Letter"))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
