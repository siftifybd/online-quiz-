package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.localization.AppLanguage
import com.example.core.theme.AccentPreset
import com.example.core.theme.AppThemeId
import com.example.core.theme.AppThemeMode
import com.example.core.theme.ThemeAppearance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "online_quiz_prefs")

data class LocalSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val onboardingComplete: Boolean = false,
    val themeId: AppThemeId = AppThemeId.MIDNIGHT_NAVY,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.DEFAULT,
    val reduceMotion: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val textScale: Float = 1.0f,
    val notifyExams: Boolean = true,
    val notifyResults: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val notifySupport: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val pushPermissionPrompted: Boolean = false,
    val rememberMe: Boolean = false,
    val savedEmail: String = "",
    val recentSearches: List<String> = emptyList()
) {
    val appearance: ThemeAppearance
        get() = ThemeAppearance(
            themeId = themeId,
            themeMode = themeMode,
            accentPreset = accentPreset,
            reduceMotion = reduceMotion,
            textScale = textScale
        )
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val THEME_ID = stringPreferencesKey("theme_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val NOTIFY_EXAMS = booleanPreferencesKey("notify_exams")
        val NOTIFY_RESULTS = booleanPreferencesKey("notify_results")
        val NOTIFY_ANNOUNCEMENTS = booleanPreferencesKey("notify_announcements")
        val NOTIFY_SUPPORT = booleanPreferencesKey("notify_support")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val PUSH_PERMISSION_PROMPTED = booleanPreferencesKey("push_permission_prompted")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val SAVED_EMAIL = stringPreferencesKey("saved_email")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    }

    val settingsFlow: Flow<LocalSettings> = context.dataStore.data.map { prefs ->
        val defaultLang = if (Locale.getDefault().language == "bn") AppLanguage.BANGLA else AppLanguage.ENGLISH
        LocalSettings(
            language = prefs[Keys.LANGUAGE]?.let { AppLanguage.fromCode(it) } ?: defaultLang,
            onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
            themeId = AppThemeId.fromId(prefs[Keys.THEME_ID]),
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
            accentPreset = AccentPreset.fromId(prefs[Keys.ACCENT_PRESET]),
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            notifyExams = prefs[Keys.NOTIFY_EXAMS] ?: true,
            notifyResults = prefs[Keys.NOTIFY_RESULTS] ?: true,
            notifyAnnouncements = prefs[Keys.NOTIFY_ANNOUNCEMENTS] ?: true,
            notifySupport = prefs[Keys.NOTIFY_SUPPORT] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: false,
            pushPermissionPrompted = prefs[Keys.PUSH_PERMISSION_PROMPTED] ?: false,
            rememberMe = prefs[Keys.REMEMBER_ME] ?: false,
            savedEmail = prefs[Keys.SAVED_EMAIL] ?: "",
            recentSearches = (prefs[Keys.RECENT_SEARCHES] ?: "")
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(5)
        )
    }

    suspend fun setPushPermissionPrompted(prompted: Boolean) {
        context.dataStore.edit { it[Keys.PUSH_PERMISSION_PROMPTED] = prompted }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    suspend fun setThemeId(themeId: AppThemeId) {
        context.dataStore.edit { it[Keys.THEME_ID] = themeId.id }
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = themeMode.id }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.id }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setNotifyExams(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_EXAMS] = enabled }
    }

    suspend fun setNotifyResults(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_RESULTS] = enabled }
    }

    suspend fun setNotifyAnnouncements(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_ANNOUNCEMENTS] = enabled }
    }

    suspend fun setNotifySupport(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_SUPPORT] = enabled }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUIET_HOURS] = enabled }
    }

    suspend fun setRememberMe(remember: Boolean, email: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME] = remember
            prefs[Keys.SAVED_EMAIL] = if (remember) email.trim() else ""
        }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.replace("\n", " ").trim().take(60)
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.RECENT_SEARCHES] ?: "")
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(5)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }
}
