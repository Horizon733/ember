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

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val FACE_ID_LOCK_ENABLED = booleanPreferencesKey("face_id_lock_enabled")
        val GRATITUDE_NUDGE_ENABLED = booleanPreferencesKey("gratitude_nudge_enabled")
        val GRATITUDE_NUDGE_TIME = stringPreferencesKey("gratitude_nudge_time")
        val WEEKLY_REVIEW_ENABLED = booleanPreferencesKey("weekly_review_enabled")
        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val TRANSCRIPTION_LANGUAGE = stringPreferencesKey("transcription_language")
        val REPLAY_AUDIO_ENABLED = booleanPreferencesKey("replay_audio_enabled")
        val TYPING_DRAFT = stringPreferencesKey("typing_draft")
    }

    val faceIdLockEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.FACE_ID_LOCK_ENABLED] ?: false }
    val gratitudeNudgeEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.GRATITUDE_NUDGE_ENABLED] ?: true }
    val gratitudeNudgeTime: Flow<String> = context.dataStore.data.map { it[PreferencesKeys.GRATITUDE_NUDGE_TIME] ?: "21:00" }
    val weeklyReviewEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.WEEKLY_REVIEW_ENABLED] ?: false }
    val nightModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.NIGHT_MODE_ENABLED] ?: false }
    val transcriptionLanguage: Flow<String> = context.dataStore.data.map { it[PreferencesKeys.TRANSCRIPTION_LANGUAGE] ?: "en" }
    val replayAudioEnabled: Flow<Boolean> = context.dataStore.data.map { it[PreferencesKeys.REPLAY_AUDIO_ENABLED] ?: true }
    val typingDraft: Flow<String> = context.dataStore.data.map { it[PreferencesKeys.TYPING_DRAFT] ?: "" }

    suspend fun setFaceIdLockEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.FACE_ID_LOCK_ENABLED] = value } }
    suspend fun setGratitudeNudgeEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.GRATITUDE_NUDGE_ENABLED] = value } }
    suspend fun setGratitudeNudgeTime(value: String) { context.dataStore.edit { it[PreferencesKeys.GRATITUDE_NUDGE_TIME] = value } }
    suspend fun setWeeklyReviewEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.WEEKLY_REVIEW_ENABLED] = value } }
    suspend fun setNightModeEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.NIGHT_MODE_ENABLED] = value } }
    suspend fun setTranscriptionLanguage(value: String) { context.dataStore.edit { it[PreferencesKeys.TRANSCRIPTION_LANGUAGE] = value } }
    suspend fun setReplayAudioEnabled(value: Boolean) { context.dataStore.edit { it[PreferencesKeys.REPLAY_AUDIO_ENABLED] = value } }
    suspend fun setTypingDraft(value: String) { context.dataStore.edit { it[PreferencesKeys.TYPING_DRAFT] = value } }
}
