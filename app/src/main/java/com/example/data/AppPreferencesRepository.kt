package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.midogramDataStore: DataStore<Preferences> by preferencesDataStore(name = "midogram_settings")

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val showOnlineStatus: Boolean = true,
    val notifyLikesAndComments: Boolean = true,
    val notifyDirectMessages: Boolean = true,
    val autoSaveStories: Boolean = true,
    val highQualityUploads: Boolean = true,
    val preventChatScreenshots: Boolean = false,
    val mutedChatIds: Set<String> = emptySet()
)

class AppPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.midogramDataStore

    val settingsFlow: Flow<AppSettingsState> = dataStore.data.map { prefs ->
        val mode = when (prefs[KEY_THEME_MODE]) {
            AppThemeMode.LIGHT.name -> AppThemeMode.LIGHT
            AppThemeMode.DARK.name -> AppThemeMode.DARK
            else -> AppThemeMode.SYSTEM
        }
        AppSettingsState(
            themeMode = mode,
            showOnlineStatus = prefs[KEY_SHOW_ONLINE_STATUS] ?: true,
            notifyLikesAndComments = prefs[KEY_NOTIFY_LIKES_COMMENTS] ?: true,
            notifyDirectMessages = prefs[KEY_NOTIFY_DIRECT_MESSAGES] ?: true,
            autoSaveStories = prefs[KEY_AUTO_SAVE_STORIES] ?: true,
            highQualityUploads = prefs[KEY_HIGH_QUALITY_UPLOADS] ?: true,
            preventChatScreenshots = prefs[KEY_PREVENT_CHAT_SCREENSHOTS] ?: false,
            mutedChatIds = prefs[KEY_MUTED_CHAT_IDS] ?: emptySet()
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setShowOnlineStatus(enabled: Boolean) {
        dataStore.edit { it[KEY_SHOW_ONLINE_STATUS] = enabled }
    }

    suspend fun setNotifyLikesAndComments(enabled: Boolean) {
        dataStore.edit { it[KEY_NOTIFY_LIKES_COMMENTS] = enabled }
    }

    suspend fun setNotifyDirectMessages(enabled: Boolean) {
        dataStore.edit { it[KEY_NOTIFY_DIRECT_MESSAGES] = enabled }
    }

    suspend fun setAutoSaveStories(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_SAVE_STORIES] = enabled }
    }

    suspend fun setHighQualityUploads(enabled: Boolean) {
        dataStore.edit { it[KEY_HIGH_QUALITY_UPLOADS] = enabled }
    }

    suspend fun setPreventChatScreenshots(enabled: Boolean) {
        dataStore.edit { it[KEY_PREVENT_CHAT_SCREENSHOTS] = enabled }
    }

    suspend fun setChatMuted(chatId: String, muted: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_MUTED_CHAT_IDS] ?: emptySet()
            prefs[KEY_MUTED_CHAT_IDS] = if (muted) current + chatId else current - chatId
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_SHOW_ONLINE_STATUS = booleanPreferencesKey("show_online_status")
        val KEY_NOTIFY_LIKES_COMMENTS = booleanPreferencesKey("notify_likes_comments")
        val KEY_NOTIFY_DIRECT_MESSAGES = booleanPreferencesKey("notify_direct_messages")
        val KEY_AUTO_SAVE_STORIES = booleanPreferencesKey("auto_save_stories")
        val KEY_HIGH_QUALITY_UPLOADS = booleanPreferencesKey("high_quality_uploads")
        val KEY_PREVENT_CHAT_SCREENSHOTS = booleanPreferencesKey("prevent_chat_screenshots")
        val KEY_MUTED_CHAT_IDS = stringSetPreferencesKey("muted_chat_ids")
    }
}
