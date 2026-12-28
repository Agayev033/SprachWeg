package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AiProviderType
import com.example.data.ai.AiProviderCatalog
import com.example.data.ai.ConnectionTestResult
import com.example.data.preferences.UserSettings
import kotlinx.coroutines.launch

@Composable
fun AiApiSettingsDialog(
    settings: UserSettings,
    initialProvider: AiProviderType = settings.preferredAiProvider,
    hasApiKey: (AiProviderType) -> Boolean,
    onSaveApiKey: (AiProviderType, String) -> Unit,
    onDeleteApiKey: (AiProviderType) -> Unit,
    onSaveProviderConfig: (AiProviderType, String, String) -> Unit,
    onSelectActiveProvider: (AiProviderType) -> Unit,
    onTestConnection: suspend (AiProviderType, String, String, String?) -> ConnectionTestResult,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedProvider by remember(initialProvider) { mutableStateOf(initialProvider) }
    var baseUrlDraft by remember { mutableStateOf("") }
    var modelDraft by remember { mutableStateOf("") }
    var apiKeyDraft by remember { mutableStateOf("") }
    var showKeyPlain by remember { mutableStateOf(false) }
    var keyRefreshTick by remember { mutableIntStateOf(0) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }

    LaunchedEffect(selectedProvider, settings.providerBaseUrls, settings.providerModels, settings.geminiBuiltinModel) {
        baseUrlDraft = settings.baseUrlFor(selectedProvider, AiProviderCatalog.defaultBaseUrl(selectedProvider))
        modelDraft = settings.modelFor(selectedProvider, AiProviderCatalog.defaultModel(selectedProvider))
        apiKeyDraft = ""
        showKeyPlain = false
        testResult = null
    }

    val savedKeyPresent = remember(selectedProvider, keyRefreshTick) {
        if (selectedProvider.requiresKey) hasApiKey(selectedProvider) else false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.tr("AI API & Model Settings")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    com.example.core.tr("Choose which AI powers your German Tutor & Writing grader. All API keys are encrypted locally with Android Keystore (AES-256-GCM)."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Provider selector strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiProviderType.entries.forEach { provider ->
                        FilterChip(
                            selected = selectedProvider == provider,
                            onClick = { selectedProvider = provider },
                            label = { Text(provider.displayName) },
                            modifier = Modifier.testTag("api_dialog_provider_${provider.id}"),
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = AiProviderCatalog.shortProviderHint(selectedProvider),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                // Built-in Gemini model picker
                if (selectedProvider == AiProviderType.GEMINI_BUILTIN) {
                    Text(com.example.core.tr("Built-in Gemini Model"), style = MaterialTheme.typography.labelLarge)
                    AiProviderCatalog.builtinGeminiModels.forEach { option ->
                        val isSelected = modelDraft == option.id
                        Surface(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = RoundedCornerShape(12.dp),
                            onClick = { modelDraft = option.id },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { modelDraft = option.id },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(option.label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        option.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick presets for Custom OpenAI-Compatible
                if (selectedProvider == AiProviderType.CUSTOM_COMPAT) {
                    Text(com.example.core.tr("Quick Presets"), style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AiProviderCatalog.customApiPresets.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    baseUrlDraft = preset.baseUrl
                                    modelDraft = preset.defaultModel
                                    testResult = null
                                },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                }

                // Quick model suggestions for Gemini (Own API Key)
                if (selectedProvider == AiProviderType.GEMINI_BYOK) {
                    Text(com.example.core.tr("Suggested Gemini Models"), style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AiProviderCatalog.byokGeminiModels.forEach { modelId ->
                            FilterChip(
                                selected = modelDraft == modelId,
                                onClick = {
                                    modelDraft = modelId
                                    testResult = null
                                },
                                label = { Text(modelId) },
                            )
                        }
                    }
                }

                // API key field for key-backed providers
                if (selectedProvider.requiresKey) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.Key,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (savedKeyPresent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                if (savedKeyPresent) "API key saved (encrypted)" else "API key not set yet",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (savedKeyPresent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (savedKeyPresent) {
                            IconButton(
                                onClick = {
                                    onDeleteApiKey(selectedProvider)
                                    keyRefreshTick++
                                    testResult = null
                                },
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete saved API key",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = {
                            apiKeyDraft = it
                            testResult = null
                        },
                        label = { Text(com.example.core.tr(if (savedKeyPresent) "Replace API key (leave blank to keep)" else "Paste API key")) },
                        singleLine = true,
                        visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKeyPlain = !showKeyPlain }) {
                                Icon(
                                    if (showKeyPlain) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showKeyPlain) "Hide API key" else "Show API key",
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_dialog_key_input"),
                    )
                }

                // Model ID field for third-party providers & Gemini BYOK
                if (AiProviderCatalog.supportsModelSelection(selectedProvider) &&
                    selectedProvider != AiProviderType.GEMINI_BUILTIN
                ) {
                    OutlinedTextField(
                        value = modelDraft,
                        onValueChange = {
                            modelDraft = it
                            testResult = null
                        },
                        label = { Text(com.example.core.tr("Model ID")) },
                        placeholder = { Text(AiProviderCatalog.defaultModel(selectedProvider)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_dialog_model_input"),
                    )
                }

                // Base URL field (editable for OpenAI-compatible, Anthropic, OpenRouter, Gemini BYOK)
                if (AiProviderCatalog.supportsCustomBaseUrl(selectedProvider)) {
                    OutlinedTextField(
                        value = baseUrlDraft,
                        onValueChange = {
                            baseUrlDraft = it
                            testResult = null
                        },
                        label = { Text(com.example.core.tr("Base URL")) },
                        placeholder = { Text(AiProviderCatalog.defaultBaseUrl(selectedProvider)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_dialog_baseurl_input"),
                    )
                }

                // Test Connection button + result banner
                OutlinedButton(
                    onClick = {
                        testing = true
                        testResult = null
                        scope.launch {
                            val result = onTestConnection(
                                selectedProvider,
                                baseUrlDraft,
                                modelDraft,
                                apiKeyDraft.takeIf { it.isNotBlank() },
                            )
                            testResult = result
                            testing = false
                        }
                    },
                    enabled = !testing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_dialog_test_btn"),
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(com.example.core.tr(if (testing) "Testing connection..." else "Test Connection"))
                }

                testResult?.let { result ->
                    Surface(
                        color = if (result.success) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                if (result.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (result.success) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = result.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (result.success) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedProvider.requiresKey && apiKeyDraft.isNotBlank()) {
                        onSaveApiKey(selectedProvider, apiKeyDraft)
                    }
                    onSaveProviderConfig(selectedProvider, baseUrlDraft, modelDraft)
                    onSelectActiveProvider(selectedProvider)
                    onDismiss()
                },
                modifier = Modifier.testTag("api_dialog_save_btn"),
            ) {
                Text(com.example.core.tr("Save & Use"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.example.core.tr("Close"))
            }
        },
    )
}
