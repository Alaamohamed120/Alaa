package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nileSpeakDataStore by preferencesDataStore(name = "nilespeak_prefs")

data class LocalAppPreferences(
    val darkModePref: String = "SYSTEM",
    val fontScalePref: String = "NORMAL",
    val preferredAccent: String = "US",
    val speechRate: Double = 1.0,
    val arabicHelpEnabled: Boolean = true,
    val microModeEnabled: Boolean = false,
    val dailyGoalMinutes: Int = 10,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
) {
    val fontScaleMultiplier: Float
        get() = if (fontScalePref == "LARGE") 1.15f else 1.0f
}

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode_pref")
        val FONT_SCALE = stringPreferencesKey("font_scale_pref")
        val ACCENT = stringPreferencesKey("preferred_accent")
        val SPEECH_RATE = doublePreferencesKey("speech_rate")
        val ARABIC_HELP = booleanPreferencesKey("arabic_help_enabled")
        val MICRO_MODE = booleanPreferencesKey("micro_mode_enabled")
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.nileSpeakDataStore.data.map { prefs ->
        LocalAppPreferences(
            darkModePref = prefs[Keys.DARK_MODE] ?: "SYSTEM",
            fontScalePref = prefs[Keys.FONT_SCALE] ?: "NORMAL",
            preferredAccent = prefs[Keys.ACCENT] ?: "US",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0,
            arabicHelpEnabled = prefs[Keys.ARABIC_HELP] ?: true,
            microModeEnabled = prefs[Keys.MICRO_MODE] ?: false,
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL] ?: 10,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
        )
    }

    suspend fun syncFromProfile(
        darkModePref: String,
        fontScalePref: String,
        preferredAccent: String,
        speechRate: Double,
        arabicHelpEnabled: Boolean,
        microModeEnabled: Boolean,
        dailyGoalMinutes: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
    ) {
        context.nileSpeakDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = darkModePref
            prefs[Keys.FONT_SCALE] = fontScalePref
            prefs[Keys.ACCENT] = preferredAccent
            prefs[Keys.SPEECH_RATE] = speechRate
            prefs[Keys.ARABIC_HELP] = arabicHelpEnabled
            prefs[Keys.MICRO_MODE] = microModeEnabled
            prefs[Keys.DAILY_GOAL] = dailyGoalMinutes
            prefs[Keys.REMINDER_ENABLED] = reminderEnabled
            prefs[Keys.REMINDER_HOUR] = reminderHour
            prefs[Keys.REMINDER_MINUTE] = reminderMinute
        }
    }

    suspend fun updateTheme(darkModePref: String) {
        context.nileSpeakDataStore.edit { it[Keys.DARK_MODE] = darkModePref }
    }

    suspend fun updateFontScale(fontScalePref: String) {
        context.nileSpeakDataStore.edit { it[Keys.FONT_SCALE] = fontScalePref }
    }
}
