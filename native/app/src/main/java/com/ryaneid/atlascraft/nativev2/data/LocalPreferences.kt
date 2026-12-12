package com.ryaneid.atlascraft.nativev2.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

enum class ThemeChoice(val label: String) { System("System"), Light("Light"), Dark("Dark") }

data class ProfilePreferences(
    val name: String = "Explorer",
    val theme: ThemeChoice = ThemeChoice.System,
    val quizSound: Boolean = true,
    val autoAdvance: Boolean = false,
)

private val Context.profileStore by preferencesDataStore("profile")

class LocalPreferences(context: Context) {
    private val store = context.applicationContext.profileStore
    private val name = stringPreferencesKey("name")
    private val theme = stringPreferencesKey("theme")
    private val quizSound = booleanPreferencesKey("quiz_sound")
    private val autoAdvance = booleanPreferencesKey("quiz_advance")

    val profile = store.data.map { preferences ->
        ProfilePreferences(
            name = preferences[name] ?: "Explorer",
            theme = ThemeChoice.entries.firstOrNull { it.name == preferences[theme] } ?: ThemeChoice.System,
            quizSound = preferences[quizSound] ?: true,
            autoAdvance = preferences[autoAdvance] ?: false,
        )
    }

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
}
