package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.core.AiProviderType
import com.example.core.LocalAppStrings
import com.example.data.database.AiMessageEntity
import com.example.data.preferences.UserSettings
import com.example.ui.AiChatUiState
import com.example.ui.components.ConnectionPill
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private val scenarios = listOf(
    "Everyday Conversation",
    "Introducing Yourself",
    "Ordering Food",
    "Shopping",
    "Asking Directions",
    "Hotel Reservation",
    "Job Interview",
    "University Conversation",
)

@Composable
fun AiTutorScreen(
    settings: UserSettings,
    isOnline: Boolean,
    selectedScenario: String,
    messages: List<AiMessageEntity>,
    uiState: AiChatUiState,
    onBack: () -> Unit,
    onScenarioChange: (String) -> Unit,
    onProviderChange: (AiProviderType) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        SubScreenHeader(
            title = strings.aiTutorTitle,
            subtitle = "${settings.preferredAiProvider.displayName} · ${settings.currentLevel.code}",
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ConnectionPill(isOnline, settings.offlineModeOnly)
                    IconButton(onClick = onClearChat) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear chat")
                    }
                }
            },
        )

        // Provider chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiProviderType.entries.forEach { provider ->
                FilterChip(
                    selected = settings.preferredAiProvider == provider,
                    onClick = { onProviderChange(provider) },
                    label = { Text(provider.displayName) },
                )
            }
        }

        // Scenario chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            scenarios.forEach { sc ->
                FilterChip(
                    selected = selectedScenario == sc,
                    onClick = { onScenarioChange(sc) },
                    label = { Text(sc) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Start a German conversation", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Try typing: \"Hallo! Ich lerne Deutsch und möchte einen Kaffee bestellen.\" Corrections appear calmly below each tutor reply in ${settings.supportLanguage.nativeName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        tonalElevation = if (isUser) 0.dp else 1.dp,
                        modifier = Modifier.fillMaxWidth(0.86f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            if (msg.correctionNote.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        msg.correctionNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                            if (!isUser && msg.providerUsed.isNotBlank()) {
                                Text(
                                    msg.providerUsed,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            when (uiState) {
                AiChatUiState.Loading -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Tutor is thinking...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is AiChatUiState.Streaming -> item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(0.86f),
                    ) {
                        Text(uiState.partialText, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is AiChatUiState.Error -> item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            uiState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                AiChatUiState.Idle -> {}
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Write in German...") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("ai_tutor_input"),
                maxLines = 3,
            )
            IconButton(
                onClick = {
                    val text = draft
                    draft = ""
                    onSendMessage(text)
                },
                enabled = draft.isNotBlank() && uiState !is AiChatUiState.Loading,
                modifier = Modifier.testTag("ai_tutor_send_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
