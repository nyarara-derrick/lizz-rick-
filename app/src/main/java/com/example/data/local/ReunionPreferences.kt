package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "us_preferences")

class ReunionPreferences(private val context: Context) {

    companion object {
        private val KEY_REUNION_TARGET_MILLIS = longPreferencesKey("reunion_target_millis")
        private val KEY_BACKGROUND_MUSIC_PATH = stringPreferencesKey("background_music_path")
        private val KEY_SELECTED_APP_ICON = stringPreferencesKey("selected_app_icon")
        private val KEY_LAST_JAR_RESET_AT = longPreferencesKey("last_jar_reset_at")
        private val KEY_CHAT_THEME_ID = stringPreferencesKey("chat_theme_id")
        private val KEY_ACTIVE_SENDER = stringPreferencesKey("active_sender")
        private val KEY_APP_THEME_ID = stringPreferencesKey("app_theme_id")
        const val ICON_BUTTERFLY = "butterfly"
        const val ICON_HEART = "heart"
        const val ICON_COUPLE = "couple"
        const val ICON_CUSTOM = "custom"
        const val DEFAULT_CHAT_THEME = "royal_purple_butterfly"
        const val DEFAULT_APP_THEME = "midnight_violet"
    }

    val reunionTargetMillis: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_REUNION_TARGET_MILLIS] ?: SeedData.defaultReunionMillis()
    }

    val backgroundMusicPath: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_BACKGROUND_MUSIC_PATH]
    }

    val selectedAppIconKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_APP_ICON] ?: ICON_BUTTERFLY
    }

    val chatThemeId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CHAT_THEME_ID] ?: DEFAULT_CHAT_THEME
    }

    val activeSender: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_SENDER] ?: "Rick"
    }

    val appThemeId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_APP_THEME_ID] ?: DEFAULT_APP_THEME
    }

    suspend fun getBackgroundMusicPathSync(): String? = backgroundMusicPath.first()

    suspend fun getSelectedAppIconKeySync(): String = selectedAppIconKey.first()

    suspend fun getLastJarResetAtSync(): Long = context.dataStore.data.first()[KEY_LAST_JAR_RESET_AT] ?: 0L

    suspend fun updateReunionTargetMillis(targetMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_REUNION_TARGET_MILLIS] = targetMillis
        }
    }

    suspend fun updateBackgroundMusicPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(KEY_BACKGROUND_MUSIC_PATH)
            } else {
                prefs[KEY_BACKGROUND_MUSIC_PATH] = path
            }
        }
    }

    suspend fun updateSelectedAppIconKey(iconKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_APP_ICON] = iconKey
        }
    }

    suspend fun updateLastJarResetAt(resetAtMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_JAR_RESET_AT] = resetAtMillis
        }
    }

    suspend fun updateChatThemeId(themeId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CHAT_THEME_ID] = themeId
        }
    }

    suspend fun updateActiveSender(sender: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_SENDER] = sender
        }
    }

    suspend fun updateAppThemeId(themeId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_THEME_ID] = themeId
        }
    }
}
