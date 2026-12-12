package com.ryaneid.atlascraft.nativev2.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ryaneid.atlascraft.nativev2.domain.DailyFocus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeChoice(val label: String) { System("System"), Light("Light"), Dark("Dark") }

data class ProfilePreferences(
    val name: String = "Explorer",
    val theme: ThemeChoice = ThemeChoice.System,
    val quizSound: Boolean = true,
    val autoAdvance: Boolean = false,
    val dailyGoal: Int = 3,
    val reminderMinute: Int? = null,
    val dailyFocus: DailyFocus = DailyFocus.COUNTRIES,
)

data class BackupProfile(val profile: ProfilePreferences, val notifiedDay: Long?)

private val Context.profileStore by preferencesDataStore("profile")

class LocalPreferences(context: Context) {
    private val store = context.applicationContext.profileStore
    private val name = stringPreferencesKey("name")
    private val theme = stringPreferencesKey("theme")
    private val quizSound = booleanPreferencesKey("quiz_sound")
    private val autoAdvance = booleanPreferencesKey("quiz_advance")
    private val dailyGoal = intPreferencesKey("daily_goal")
    private val dailyFocus = stringPreferencesKey("daily_focus")
    private val reminder = intPreferencesKey("reminder_minute")
    private val notifiedDay = androidx.datastore.preferences.core.longPreferencesKey("notified_day")

    val profile = store.data.map(::profileFrom)

    private fun profileFrom(preferences: Preferences) =
        ProfilePreferences(
            name = preferences[name] ?: "Explorer",
            theme = ThemeChoice.entries.firstOrNull { it.name == preferences[theme] } ?: ThemeChoice.System,
            quizSound = preferences[quizSound] ?: true,
            autoAdvance = preferences[autoAdvance] ?: false,
            dailyGoal = preferences[dailyGoal] ?: 3,
            reminderMinute = preferences[reminder]?.takeIf { it in 0..1439 },
            dailyFocus = DailyFocus.entries.firstOrNull { it.name == preferences[dailyFocus] } ?: DailyFocus.COUNTRIES,
        )

    suspend fun rename(value: String) {
        store.edit { it[name] = value.trim().take(32).ifBlank { "Explorer" } }
    }

    suspend fun setTheme(value: ThemeChoice) {
        store.edit { it[theme] = value.name }
    }

    suspend fun setQuizSound(enabled: Boolean) {
        store.edit { it[quizSound] = enabled }
    }

    suspend fun setAutoAdvance(enabled: Boolean) {
        store.edit { it[autoAdvance] = enabled }
    }

    suspend fun setDailyGoal(goal: Int) {
        if (goal in com.ryaneid.atlascraft.nativev2.domain.dailyGoals) store.edit { it[dailyGoal] = goal }
    }

    suspend fun setDailyFocus(focus: DailyFocus) {
        store.edit { it[dailyFocus] = focus.name }
    }

    suspend fun setReminder(minute: Int?) {
        store.edit { preferences ->
            if (minute == null) preferences.remove(reminder)
            else if (minute in 0..1439) preferences[reminder] = minute
        }
    }

    suspend fun claimReminderDay(day: Long): Boolean {
        var claimed = false
        store.edit { preferences ->
            if (day > (preferences[notifiedDay] ?: Long.MIN_VALUE)) {
                preferences[notifiedDay] = day
                claimed = true
            }
        }
        return claimed
    }

    suspend fun backupProfile(): BackupProfile {
        val values = store.data.first()
        return BackupProfile(profileFrom(values), values[notifiedDay])
    }

    suspend fun restoreProfile(backup: BackupProfile) {
        val profile = backup.profile
        store.edit { preferences ->
            preferences[name] = profile.name
            preferences[theme] = profile.theme.name
            preferences[quizSound] = profile.quizSound
            preferences[autoAdvance] = profile.autoAdvance
            preferences[dailyGoal] = profile.dailyGoal
            preferences[dailyFocus] = profile.dailyFocus.name
            profile.reminderMinute?.let { preferences[reminder] = it } ?: preferences.remove(reminder)
            backup.notifiedDay?.let { preferences[notifiedDay] = it } ?: preferences.remove(notifiedDay)
        }
    }
}
