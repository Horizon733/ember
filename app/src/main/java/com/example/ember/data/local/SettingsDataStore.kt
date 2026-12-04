package com.example.ember.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Light, dark, or whatever the phone uses. */
enum class ThemeMode(val label: String) { SYSTEM("Match phone"), LIGHT("Light"), DARK("Dark") }

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val USER_NAME = stringPreferencesKey("user_name")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val GRATITUDE_NUDGE_ENABLED = booleanPreferencesKey("gratitude_nudge_enabled")
        val GRATITUDE_NUDGE_TIME = stringPreferencesKey("gratitude_nudge_time")
        val WEEKLY_REVIEW_ENABLED = booleanPreferencesKey("weekly_review_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val KEEP_ORIGINAL_AUDIO = booleanPreferencesKey("keep_original_audio")
        val TYPING_DRAFT = stringPreferencesKey("typing_draft")
        val SHOW_PERF_OVERLAY = booleanPreferencesKey("show_perf_overlay")
        val DEMO_SEEDED = booleanPreferencesKey("demo_seeded")
    }

    /** Optional — used for "Good morning, <name>". Empty means "don't use a name". */
    val userName: Flow<String> = context.dataStore.data.map { it[PreferencesKeys.USER_NAME] ?: "" }
    suspend fun setUserName(value: String) { context.dataStore.edit { it[PreferencesKeys.USER_NAME] = value.trim() } }

    /** Ask for fingerprint / face / screen lock before showing the journal. */
    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.APP_LOCK_ENABLED] ?: false }
    suspend fun setAppLockEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.APP_LOCK_ENABLED] = value } }

    /** Live CPU / GPU / RAM pill on top of every screen (demo builds only). */
    val showPerfOverlay: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.SHOW_PERF_OVERLAY] ?: false }
    suspend fun setShowPerfOverlay(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.SHOW_PERF_OVERLAY] = value } }

    val gratitudeNudgeEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.GRATITUDE_NUDGE_ENABLED] ?: false }
    val gratitudeNudgeTime: Flow<String> = context.dataStore.data.map { it[PreferencesKeys.GRATITUDE_NUDGE_TIME] ?: "21:00" }
    val weeklyReviewEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.WEEKLY_REVIEW_ENABLED] ?: false }
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.entries.firstOrNull { it.name == prefs[PreferencesKeys.THEME_MODE] } ?: ThemeMode.SYSTEM
    }
    /** Off → the recording is deleted once it has been transcribed (only the text is kept). */
    val keepOriginalAudio: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.KEEP_ORIGINAL_AUDIO] ?: true }
    val typingDraft: Flow<String> = context.dataStore.data.map { it[PreferencesKeys.TYPING_DRAFT] ?: "" }
    /** Demo flavor only: sample entries were added once, never add them again. */
    val demoSeeded: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.DEMO_SEEDED] ?: false }

    suspend fun setGratitudeNudgeEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.GRATITUDE_NUDGE_ENABLED] = value } }
    suspend fun setGratitudeNudgeTime(value: String) { context.dataStore.edit { it[PreferencesKeys.GRATITUDE_NUDGE_TIME] = value } }
    suspend fun setWeeklyReviewEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.WEEKLY_REVIEW_ENABLED] = value } }
    suspend fun setThemeMode(value: ThemeMode) { context.dataStore.edit { it[PreferencesKeys.THEME_MODE] = value.name } }
    suspend fun setKeepOriginalAudio(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.KEEP_ORIGINAL_AUDIO] = value } }
    suspend fun setTypingDraft(value: String) { context.dataStore.edit { it[PreferencesKeys.TYPING_DRAFT] = value } }
    suspend fun setDemoSeeded(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.DEMO_SEEDED] = value } }
}
