package com.example.ui.screens

import com.example.core.tr
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.AiProviderType
import com.example.core.LocalAppStrings
import com.example.data.ai.AiProviderCatalog
import com.example.data.ai.AiTutorScenarios
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.NativeLlamaBridge
import com.example.data.database.AiMessageEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.preferences.UserSettings
import com.example.ui.AiChatUiState
import com.example.ui.components.ConnectionPill
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay

@Composable
fun AiTutorScreen(
    settings: UserSettings,
    isOnline: Boolean,
    selectedScenario: String,
    messages: List<AiMessageEntity>,
    downloads: List<DownloadItemEntity>,
    uiState: AiChatUiState,
    onBack: () -> Unit,
    onScenarioChange: (String) -> Unit,
    onProviderChange: (AiProviderType) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenDownloads: () -> Unit,
    onSpeak: (String) -> Unit = {},
    hasApiKey: (AiProviderType) -> Boolean = { false },
    onSaveApiKey: (AiProviderType, String) -> Unit = { _, _ -> },
    onDeleteApiKey: (AiProviderType) -> Unit = {},
    onSaveProviderConfig: (AiProviderType, String, String) -> Unit = { _, _, _ -> },
    onTestConnection: suspend (AiProviderType, String, String, String?) -> ConnectionTestResult = { _, _, _, _ ->
        ConnectionTestResult(false, "Unavailable")
    },
    onDisableOfflineMode: () -> Unit = {},
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showApiSettings by remember { mutableStateOf(false) }
    var keyRefreshTick by remember { mutableIntStateOf(0) }
    var autoSpeakReplies by remember { mutableStateOf(false) }
    var handsFreeMode by remember { mutableStateOf(false) }
    var isVoiceListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var lastSpokenMsgId by remember { mutableStateOf<Long?>(null) }
    var pendingRestartTick by remember { mutableIntStateOf(0) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(Unit) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun startVoiceTurn() {
        val sr = speechRecognizer ?: run {
            voiceStatus = "Speech recognition unavailable on this device."
            return
        }
        voiceStatus = null
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isVoiceListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isVoiceListening = false }
            override fun onError(error: Int) {
                isVoiceListening = false
                voiceStatus = "Voice input ended (code $error). Try again."
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                if (spoken.isNotBlank()) {
                    voiceStatus = null
                    onSendMessage(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) draft = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.germanRegionTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in German...")
        }
        sr.startListening(intent)
    }

    val voicePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceTurn() else voiceStatus = "Microphone permission denied."
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                keyRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(messages.size, autoSpeakReplies, handsFreeMode) {
        val latest = messages.lastOrNull { it.role == "assistant" }
        val shouldSpeak = autoSpeakReplies || handsFreeMode
        if (shouldSpeak && latest != null && latest.id != lastSpokenMsgId) {
            lastSpokenMsgId = latest.id
            onSpeak(latest.text)
            if (handsFreeMode) {
                val estReadMs = (latest.text.length * 55L).coerceIn(2200L, 9000L)
                delay(estReadMs)
                pendingRestartTick++
            }
        } else if (!shouldSpeak && latest != null) {
            lastSpokenMsgId = latest.id
        }
    }

    LaunchedEffect(pendingRestartTick, handsFreeMode) {
        if (handsFreeMode && pendingRestartTick > 0 && !isVoiceListening && uiState !is AiChatUiState.Loading) {
            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                startVoiceTurn()
            } else {
                handsFreeMode = false
                voiceStatus = "Microphone permission needed for Hands-Free mode."
            }
        }
    }

    val listState = rememberLazyListState()
    val scenarioSpec = remember(selectedScenario) { AiTutorScenarios.byId(selectedScenario) }
    val scenarioLabel = scenarioSpec.labelFor(settings.uiLanguage)
    val activeModelLabel = remember(settings.preferredAiProvider, settings.geminiBuiltinModel, settings.providerModels, settings.customApiModel) {
        settings.modelFor(settings.preferredAiProvider, AiProviderCatalog.defaultModel(settings.preferredAiProvider))
    }
    val activeBaseUrl = remember(settings.preferredAiProvider, settings.providerBaseUrls, settings.customApiBaseUrl) {
        settings.baseUrlFor(settings.preferredAiProvider, AiProviderCatalog.defaultBaseUrl(settings.preferredAiProvider))
    }
    val isLocalCustomEndpoint = remember(settings.preferredAiProvider, activeBaseUrl) {
        settings.preferredAiProvider == AiProviderType.CUSTOM_COMPAT && AiProviderCatalog.isLocalHostUrl(activeBaseUrl)
    }
    val savedKeyPresent = remember(settings.preferredAiProvider, keyRefreshTick) {
        if (settings.preferredAiProvider.requiresKey) hasApiKey(settings.preferredAiProvider) else false
    }
    val isKeyMissing = remember(settings.preferredAiProvider, activeBaseUrl, savedKeyPresent) {
        AiProviderCatalog.isMissingApiKey(settings.preferredAiProvider, activeBaseUrl, savedKeyPresent)
    }

    if (showApiSettings) {
        AiApiSettingsDialog(
            settings = settings,
            initialProvider = settings.preferredAiProvider,
            hasApiKey = hasApiKey,
            onSaveApiKey = { provider, key ->
                onSaveApiKey(provider, key)
                keyRefreshTick++
            },
            onDeleteApiKey = { provider ->
                onDeleteApiKey(provider)
                keyRefreshTick++
            },
            onSaveProviderConfig = { provider, baseUrl, model ->
                onSaveProviderConfig(provider, baseUrl, model)
                keyRefreshTick++
            },
            onSelectActiveProvider = onProviderChange,
            onTestConnection = onTestConnection,
            onDismiss = {
                showApiSettings = false
                keyRefreshTick++
            },
        )
    }

    val completedGgufModels = remember(downloads) {
        downloads.filter {
            (it.category == "gguf_model" || it.category == "local_import") &&
                it.status == "completed" &&
                it.localPath.isNotBlank()
        }
    }
    val activeGguf = remember(completedGgufModels, settings.activeGgufModelId) {
        completedGgufModels.firstOrNull { it.id == settings.activeGgufModelId }
            ?: completedGgufModels.firstOrNull()
    }

    LaunchedEffect(messages.size, uiState, selectedScenario) {
        val targetIndex = messages.size + if (uiState !is AiChatUiState.Idle) 1 else 0
        if (targetIndex > 0) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        val providerBadge = if (activeModelLabel.isNotBlank()) {
            "${settings.preferredAiProvider.displayName} ($activeModelLabel)"
        } else {
            settings.preferredAiProvider.displayName
        }
        val keyStatusSuffix = when {
            isKeyMissing -> " · Key needed"
            isLocalCustomEndpoint -> " · Local endpoint"
            else -> ""
        }
        SubScreenHeader(
            title = strings.aiTutorTitle,
            subtitle = "$scenarioLabel · $providerBadge · ${settings.currentLevel.code}$keyStatusSuffix",
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ConnectionPill(isOnline, settings.offlineModeOnly)
                    IconButton(
                        onClick = { showApiSettings = true },
                        modifier = Modifier.testTag("ai_tutor_api_settings_btn"),
                    ) {
                        Icon(
                            Icons.Filled.Tune,
                            contentDescription = "AI API settings",
                            tint = if (isKeyMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onClearChat) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear chat")
                    }
                }
            },
        )

        // Provider chips (show key indicator on key-requiring providers without a saved key)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiProviderType.entries.forEach { provider ->
                val chipBaseUrl = settings.baseUrlFor(provider, AiProviderCatalog.defaultBaseUrl(provider))
                val chipHasKey = remember(provider, keyRefreshTick) {
                    if (provider.requiresKey) hasApiKey(provider) else false
                }
                val chipMissingKey = AiProviderCatalog.isMissingApiKey(provider, chipBaseUrl, chipHasKey)
                FilterChip(
                    selected = settings.preferredAiProvider == provider,
                    onClick = { onProviderChange(provider) },
                    leadingIcon = if (chipMissingKey) {
                        {
                            Icon(
                                Icons.Filled.Key,
                                contentDescription = "API key missing",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else null,
                    label = { Text(provider.displayName) },
                    modifier = Modifier.testTag("ai_provider_${provider.name.lowercase()}"),
                )
            }
        }

        // Scenario chips (switching opens dedicated conversation + greeting immediately)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiTutorScenarios.all.forEach { sc ->
                FilterChip(
                    selected = selectedScenario == sc.id,
                    onClick = { onScenarioChange(sc.id) },
                    label = { Text(sc.labelFor(settings.uiLanguage)) },
                    modifier = Modifier.testTag("ai_scenario_${sc.sessionId}"),
                )
            }
            FilterChip(
                selected = autoSpeakReplies,
                onClick = { autoSpeakReplies = !autoSpeakReplies },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(if (autoSpeakReplies) "Auto-Speak On" else "Auto-Speak") },
                modifier = Modifier.testTag("ai_tutor_auto_speak_chip"),
            )
            FilterChip(
                selected = handsFreeMode,
                onClick = {
                    if (handsFreeMode) {
                        handsFreeMode = false
                        speechRecognizer?.stopListening()
                        isVoiceListening = false
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        handsFreeMode = true
                        autoSpeakReplies = true
                        if (hasPerm) {
                            startVoiceTurn()
                        } else {
                            voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                leadingIcon = {
                    Icon(
                        if (handsFreeMode) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text(if (handsFreeMode) "Live: ON" else "Hands-Free") },
                modifier = Modifier.testTag("ai_tutor_hands_free_chip"),
            )
        }

        if (handsFreeMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (isVoiceListening) "● Live Hands-Free: Listening in German…"
                        else if (uiState is AiChatUiState.Loading) "● Live Hands-Free: Tutor thinking…"
                        else "● Live Hands-Free: Ready for next turn",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        handsFreeMode = false
                        speechRecognizer?.stopListening()
                        isVoiceListening = false
                    }) { Text(tr("Stop")) }
                }
            }
        }

        // Missing API key warning banner shown immediately when a key-backed provider has no saved key
        if (isKeyMissing) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("ai_tutor_missing_key_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = com.example.core.trf("No API key saved for {1}. Add your key to start chatting, or switch to Gemini (Built-in) / Offline Rule Tutor.", settings.preferredAiProvider.displayName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { showApiSettings = true },
                            modifier = Modifier.testTag("ai_tutor_missing_key_add_btn"),
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Add API Key"))
                        }
                        OutlinedButton(onClick = { onProviderChange(AiProviderType.OFFLINE_RULES) }) {
                            Text(tr("Use Offline Tutor"))
                        }
                    }
                }
            }
        } else if (isLocalCustomEndpoint) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.Memory,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = com.example.core.trf("Local endpoint configured ({1}) — no API key needed.", activeBaseUrl),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { showApiSettings = true }) {
                        Text(tr("Configure"))
                    }
                }
            }
        }

        // Active Local GGUF banner when Local AI is selected
        if (settings.preferredAiProvider == AiProviderType.LOCAL_GGUF) {
            Surface(
                color = if (NativeLlamaBridge.isAvailable && activeGguf != null) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.Memory,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = when {
                            activeGguf == null -> "No GGUF model downloaded yet."
                            NativeLlamaBridge.isAvailable -> "Active: ${activeGguf.title.substringBefore(" (")} · On-device"
                            else -> "Model saved (${activeGguf.title.substringBefore(" (")}) — llama.cpp .so not bundled in this build."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenDownloads) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Models"))
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Active scenario card + German opening prompt
            item(key = "scenario_intro_${scenarioSpec.id}") {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = scenarioLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(onClick = { onSpeak(scenarioSpec.openingDe) }) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = strings.playAudio,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Text(
                            text = scenarioSpec.openingDe,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = scenarioSpec.openingTipFor(settings.supportLanguage),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        msg.providerUsed,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    TextButton(onClick = { onSpeak(msg.text) }) {
                                        Text(strings.playAudio, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (uiState) {
                AiChatUiState.Loading -> item(key = "loading_state") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(tr("Tutor is thinking..."), style = MaterialTheme.typography.bodySmall)
                    }
                }
                is AiChatUiState.Streaming -> item(key = "streaming_state") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(0.86f),
                    ) {
                        Text(uiState.partialText, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is AiChatUiState.Error -> item(key = "error_state") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                uiState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (settings.offlineModeOnly && settings.preferredAiProvider != AiProviderType.OFFLINE_RULES && settings.preferredAiProvider != AiProviderType.LOCAL_GGUF) {
                                    OutlinedButton(onClick = onDisableOfflineMode) {
                                        Text(tr("Turn Off Offline Mode"))
                                    }
                                }
                                OutlinedButton(onClick = { showApiSettings = true }) {
                                    Text(tr("API Settings"))
                                }
                                if (settings.preferredAiProvider == AiProviderType.LOCAL_GGUF) {
                                    OutlinedButton(onClick = onOpenDownloads) {
                                        Text(tr("Open Downloads"))
                                    }
                                }
                                OutlinedButton(onClick = { onProviderChange(AiProviderType.OFFLINE_RULES) }) {
                                    Text(tr("Use Offline Tutor"))
                                }
                            }
                        }
                    }
                }
                AiChatUiState.Idle -> {}
            }
        }

        // One-tap scenario starter chips (visible when chat is short)
        if (messages.size <= 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                scenarioSpec.starterReplies.forEach { reply ->
                    AssistChip(
                        onClick = { onSendMessage(reply) },
                        enabled = uiState !is AiChatUiState.Loading,
                        label = { Text(reply, maxLines = 1) },
                    )
                }
            }
        }

        voiceStatus?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = {
                    if (isVoiceListening) {
                        speechRecognizer?.stopListening()
                        isVoiceListening = false
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) startVoiceTurn() else voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                enabled = uiState !is AiChatUiState.Loading,
                modifier = Modifier.testTag("ai_tutor_voice_btn"),
            ) {
                Icon(
                    imageVector = if (isVoiceListening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isVoiceListening) "Stop voice input" else "Speak in German",
                    tint = if (isVoiceListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        com.example.core.tr(when {
                            isVoiceListening -> "Listening in German..."
                            isKeyMissing -> "Add ${settings.preferredAiProvider.displayName} key to chat..."
                            else -> "Write or tap mic in German..."
                        }
                    ))
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_tutor_input"),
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
