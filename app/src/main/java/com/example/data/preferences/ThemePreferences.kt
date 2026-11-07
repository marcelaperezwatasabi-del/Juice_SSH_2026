package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "termuxdeck_settings")

enum class AppThemeMode(val displayName: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    AMBER("Ámbar")
}

class ThemePreferences(private val context: Context) {
    companion object {
        private val THEME_KEY = stringPreferencesKey("theme_mode")
    }

    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map { preferences ->
        val savedName = preferences[THEME_KEY] ?: AppThemeMode.DARK.name
        try {
            AppThemeMode.valueOf(savedName)
        } catch (_: Exception) {
            AppThemeMode.DARK
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = mode.name
        }
    }
}
