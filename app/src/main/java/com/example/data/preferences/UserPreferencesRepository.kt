package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AiProviderType
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.core.ThemeMode
import com.example.core.UiLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sprachweg_prefs")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val uiLanguage: UiLanguage = UiLanguage.EN,
    val supportLanguage: SupportLanguage = SupportLanguage.EN,
    val currentLevel: CefrLevel = CefrLevel.A0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val audioSpeed: Float = 1.0f,
    val germanRegionTag: String = "de-DE",
    val dailyGoalMinutes: Int = 15,
    val dailyGoalCards: Int = 15,
    val notificationsEnabled: Boolean = false,
    val offlineModeOnly: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val preferredAiProvider: AiProviderType = AiProviderType.GEMINI_BUILTIN,
    val customApiBaseUrl: String = "https://api.openai.com/v1/",
    val customApiModel: String = "gpt-4o-mini",
    val geminiBuiltinModel: String = "gemini-4-hydrogen",
    val providerBaseUrls: Map<String, String> = emptyMap(),
    val providerModels: Map<String, String> = emptyMap(),
    val activeGgufModelId: String = "",
    val micPrivacyAccepted: Boolean = false,
    val downloadFolderUri: String = "",
    val downloadFolderLabel: String = "",
) {
    fun baseUrlFor(provider: AiProviderType, fallbackDefault: String): String {
        val stored = providerBaseUrls[provider.id]?.trim()
        if (!stored.isNullOrBlank()) return stored
        if (provider == AiProviderType.CUSTOM_COMPAT && customApiBaseUrl.isNotBlank()) return customApiBaseUrl
        return fallbackDefault
    }

    fun modelFor(provider: AiProviderType, fallbackDefault: String): String {
        if (provider == AiProviderType.GEMINI_BUILTIN) return geminiBuiltinModel.ifBlank { fallbackDefault }
        val stored = providerModels[provider.id]?.trim()
        if (!stored.isNullOrBlank()) return stored
        if (provider == AiProviderType.CUSTOM_COMPAT && customApiModel.isNotBlank()) return customApiModel
        return fallbackDefault
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val UI_LANG = stringPreferencesKey("ui_lang")
        val SUPPORT_LANG = stringPreferencesKey("support_lang")
        val SUPPORT_LANG_EXPLICIT = booleanPreferencesKey("support_lang_explicit")
        val CURRENT_LEVEL = stringPreferencesKey("current_level")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")
        val GERMAN_REGION = stringPreferencesKey("german_region")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val DAILY_GOAL_CARDS = intPreferencesKey("daily_goal_cards")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val OFFLINE_MODE_ONLY = booleanPreferencesKey("offline_mode_only")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val GEMINI_BUILTIN_MODEL = stringPreferencesKey("gemini_builtin_model")
        val ACTIVE_GGUF_ID = stringPreferencesKey("active_gguf_id")
        val MIC_PRIVACY_ACCEPTED = booleanPreferencesKey("mic_privacy_accepted")
        val DOWNLOAD_FOLDER_URI = stringPreferencesKey("download_folder_uri")
        val DOWNLOAD_FOLDER_LABEL = stringPreferencesKey("download_folder_label")

        fun providerBaseUrlKey(providerId: String) = stringPreferencesKey("ai_base_url_$providerId")
        fun providerModelKey(providerId: String) = stringPreferencesKey("ai_model_$providerId")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val uiLang = UiLanguage.fromCode(prefs[Keys.UI_LANG] ?: "en")
        val storedSupport = SupportLanguage.fromCode(prefs[Keys.SUPPORT_LANG] ?: "en")
        val isSupportExplicit = prefs[Keys.SUPPORT_LANG_EXPLICIT] ?: false
        val resolvedSupport = resolveSupportLanguage(
            uiLanguage = uiLang,
            storedSupport = storedSupport,
            isExplicitOverride = isSupportExplicit,
        )
        val baseUrls = buildMap {
            AiProviderType.entries.forEach { p ->
                prefs[Keys.providerBaseUrlKey(p.id)]?.let { if (it.isNotBlank()) put(p.id, it) }
            }
        }
        val models = buildMap {
            AiProviderType.entries.forEach { p ->
                prefs[Keys.providerModelKey(p.id)]?.let { if (it.isNotBlank()) put(p.id, it) }
            }
        }
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            uiLanguage = uiLang,
            supportLanguage = resolvedSupport,
            currentLevel = CefrLevel.fromCode(prefs[Keys.CURRENT_LEVEL] ?: "A0"),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: "system"),
            audioSpeed = prefs[Keys.AUDIO_SPEED] ?: 1.0f,
            germanRegionTag = prefs[Keys.GERMAN_REGION] ?: "de-DE",
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 15,
            dailyGoalCards = prefs[Keys.DAILY_GOAL_CARDS] ?: 15,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            offlineModeOnly = prefs[Keys.OFFLINE_MODE_ONLY] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true,
            preferredAiProvider = AiProviderType.fromId(prefs[Keys.AI_PROVIDER] ?: "gemini"),
            customApiBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: "https://api.openai.com/v1/",
            customApiModel = prefs[Keys.CUSTOM_MODEL] ?: "gpt-4o-mini",
            geminiBuiltinModel = prefs[Keys.GEMINI_BUILTIN_MODEL] ?: "gemini-4-hydrogen",
            providerBaseUrls = baseUrls,
            providerModels = models,
            activeGgufModelId = prefs[Keys.ACTIVE_GGUF_ID] ?: "",
            micPrivacyAccepted = prefs[Keys.MIC_PRIVACY_ACCEPTED] ?: false,
            downloadFolderUri = prefs[Keys.DOWNLOAD_FOLDER_URI] ?: "",
            downloadFolderLabel = prefs[Keys.DOWNLOAD_FOLDER_LABEL] ?: "",
        )
    }

    suspend fun completeOnboarding(
        uiLanguage: UiLanguage,
        supportLanguage: SupportLanguage,
        level: CefrLevel,
        dailyGoalMinutes: Int,
    ) {
        val matchesUi = when (uiLanguage) {
            UiLanguage.EN -> supportLanguage == SupportLanguage.EN
            UiLanguage.AZ -> supportLanguage == SupportLanguage.AZ
            UiLanguage.TR -> supportLanguage == SupportLanguage.TR
            UiLanguage.DE -> true
        }
        context.dataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.UI_LANG] = uiLanguage.code
            it[Keys.SUPPORT_LANG] = supportLanguage.code
            it[Keys.SUPPORT_LANG_EXPLICIT] = !matchesUi
            it[Keys.CURRENT_LEVEL] = level.code
            it[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes
        }
    }

    suspend fun setUiLanguage(lang: UiLanguage, syncSupport: Boolean = true) {
        context.dataStore.edit {
            it[Keys.UI_LANG] = lang.code
            if (syncSupport) {
                when (lang) {
                    UiLanguage.EN -> {
                        it[Keys.SUPPORT_LANG] = SupportLanguage.EN.code
                        it[Keys.SUPPORT_LANG_EXPLICIT] = false
                    }
                    UiLanguage.AZ -> {
                        it[Keys.SUPPORT_LANG] = SupportLanguage.AZ.code
                        it[Keys.SUPPORT_LANG_EXPLICIT] = false
                    }
                    UiLanguage.TR -> {
                        it[Keys.SUPPORT_LANG] = SupportLanguage.TR.code
                        it[Keys.SUPPORT_LANG_EXPLICIT] = false
                    }
                    UiLanguage.DE -> Unit // Keep learner's chosen explanation language for German UI
                }
            }
        }
    }

    suspend fun setSupportLanguage(lang: SupportLanguage) {
        context.dataStore.edit {
            it[Keys.SUPPORT_LANG] = lang.code
            it[Keys.SUPPORT_LANG_EXPLICIT] = true
        }
    }

    companion object {
        fun resolveSupportLanguage(
            uiLanguage: UiLanguage,
            storedSupport: SupportLanguage,
            isExplicitOverride: Boolean,
        ): SupportLanguage {
            if (isExplicitOverride || uiLanguage == UiLanguage.DE) return storedSupport
            return when (uiLanguage) {
                UiLanguage.EN -> SupportLanguage.EN
                UiLanguage.AZ -> SupportLanguage.AZ
                UiLanguage.TR -> SupportLanguage.TR
                UiLanguage.DE -> storedSupport
            }
        }
    }

    suspend fun setCurrentLevel(level: CefrLevel) {
        context.dataStore.edit { it[Keys.CURRENT_LEVEL] = level.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAudioSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.AUDIO_SPEED] = speed.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setGermanRegion(tag: String) {
        context.dataStore.edit { it[Keys.GERMAN_REGION] = tag }
    }

    suspend fun setDailyGoals(minutes: Int, cards: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(5, 120)
            it[Keys.DAILY_GOAL_CARDS] = cards.coerceIn(5, 100)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setOfflineModeOnly(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_MODE_ONLY] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setPreferredAiProvider(provider: AiProviderType) {
        context.dataStore.edit { it[Keys.AI_PROVIDER] = provider.id }
    }

    suspend fun setCustomEndpoint(baseUrl: String, model: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_BASE_URL] = baseUrl.trim()
            it[Keys.CUSTOM_MODEL] = model.trim()
            it[Keys.providerBaseUrlKey(AiProviderType.CUSTOM_COMPAT.id)] = baseUrl.trim()
            it[Keys.providerModelKey(AiProviderType.CUSTOM_COMPAT.id)] = model.trim()
        }
    }

    suspend fun setProviderConfig(provider: AiProviderType, baseUrl: String, model: String) {
        val cleanUrl = baseUrl.trim()
        val cleanModel = model.trim()
        context.dataStore.edit {
            if (provider == AiProviderType.GEMINI_BUILTIN) {
                it[Keys.GEMINI_BUILTIN_MODEL] = cleanModel.ifBlank { "gemini-4-hydrogen" }
                return@edit
            }
            if (cleanUrl.isNotEmpty()) {
                it[Keys.providerBaseUrlKey(provider.id)] = cleanUrl
                if (provider == AiProviderType.CUSTOM_COMPAT) it[Keys.CUSTOM_BASE_URL] = cleanUrl
            } else {
                it.remove(Keys.providerBaseUrlKey(provider.id))
            }
            if (cleanModel.isNotEmpty()) {
                it[Keys.providerModelKey(provider.id)] = cleanModel
                if (provider == AiProviderType.CUSTOM_COMPAT) it[Keys.CUSTOM_MODEL] = cleanModel
            } else {
                it.remove(Keys.providerModelKey(provider.id))
            }
        }
    }

    suspend fun setGeminiBuiltinModel(modelId: String) {
        context.dataStore.edit {
            it[Keys.GEMINI_BUILTIN_MODEL] = modelId.trim().ifBlank { "gemini-4-hydrogen" }
        }
    }

    suspend fun setActiveGgufModel(modelId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_GGUF_ID] = modelId }
    }

    suspend fun setMicPrivacyAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.MIC_PRIVACY_ACCEPTED] = accepted }
    }

    suspend fun setDownloadFolder(uri: String, label: String) {
        context.dataStore.edit {
            it[Keys.DOWNLOAD_FOLDER_URI] = uri.trim()
            it[Keys.DOWNLOAD_FOLDER_LABEL] = label.trim()
        }
    }

    suspend fun resetDownloadFolder() {
        context.dataStore.edit {
            it.remove(Keys.DOWNLOAD_FOLDER_URI)
            it.remove(Keys.DOWNLOAD_FOLDER_LABEL)
        }
    }
}
