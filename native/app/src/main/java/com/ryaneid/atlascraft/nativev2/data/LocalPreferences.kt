package com.ryaneid.atlascraft.nativev2.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

enum class ThemeChoice(val label: String) { System("System"), Light("Light"), Dark("Dark") }

data class ProfilePreferences(
    val name: String = "Explorer",
    val theme: ThemeChoice = ThemeChoice.System,
)

private val Context.profileStore by preferencesDataStore("profile")

class LocalPreferences(context: Context) {
    private val store = context.applicationContext.profileStore
    private val name = stringPreferencesKey("name")
    private val theme = stringPreferencesKey("theme")

    val profile = store.data.map { preferences ->
        ProfilePreferences(
            name = preferences[name] ?: "Explorer",
            theme = ThemeChoice.entries.firstOrNull { it.name == preferences[theme] } ?: ThemeChoice.System,
        )
    }

    suspend fun rename(value: String) {
        store.edit { it[name] = value.trim().take(32).ifBlank { "Explorer" } }
    }

    suspend fun setTheme(value: ThemeChoice) {
        store.edit { it[theme] = value.name }
    }
}
