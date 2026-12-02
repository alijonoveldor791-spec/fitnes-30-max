package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fitness30_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val MAX_PUSHUPS = intPreferencesKey("max_pushups")
        val TRAINING_TIME = stringPreferencesKey("training_time")
        val GOAL_LABEL = stringPreferencesKey("goal_label")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val VOICE_COACH = booleanPreferencesKey("voice_coach")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val CURRENT_DAY_INDEX = intPreferencesKey("current_day_index")
        val SEEDED = booleanPreferencesKey("initial_seeded")
    }

    val userProfile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            weightKg = prefs[Keys.WEIGHT_KG] ?: 70f,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 178,
            maxPushUpsBaseline = prefs[Keys.MAX_PUSHUPS] ?: 30,
            trainingTimeLabel = prefs[Keys.TRAINING_TIME] ?: "Kechqurun (ishdan keyin)",
            goalLabel = prefs[Keys.GOAL_LABEL]
                ?: "Qorin yog‘ini kamaytirish, pressni tiklash va umumiy mushak rivoji",
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            voiceCoachEnabled = prefs[Keys.VOICE_COACH] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            currentDayIndex = (prefs[Keys.CURRENT_DAY_INDEX] ?: 0).coerceIn(0, 29)
        )
    }

    suspend fun getProfileOnce(): UserProfile = userProfile.first()

    suspend fun isSeeded(): Boolean = context.dataStore.data.first()[Keys.SEEDED] ?: false

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.SEEDED] = true }
    }

    suspend fun updateProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = profile.weightKg
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.MAX_PUSHUPS] = profile.maxPushUpsBaseline
            prefs[Keys.TRAINING_TIME] = profile.trainingTimeLabel
            prefs[Keys.GOAL_LABEL] = profile.goalLabel
            prefs[Keys.DARK_THEME] = profile.darkTheme
            prefs[Keys.REMINDER_ENABLED] = profile.reminderEnabled
            prefs[Keys.REMINDER_HOUR] = profile.reminderHour
            prefs[Keys.REMINDER_MINUTE] = profile.reminderMinute
            prefs[Keys.VOICE_COACH] = profile.voiceCoachEnabled
            prefs[Keys.SOUND_ENABLED] = profile.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = profile.vibrationEnabled
            prefs[Keys.CURRENT_DAY_INDEX] = profile.currentDayIndex
        }
    }

    suspend fun setCurrentDayIndex(dayIndex: Int) {
        context.dataStore.edit { it[Keys.CURRENT_DAY_INDEX] = dayIndex.coerceIn(0, 29) }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }
}
