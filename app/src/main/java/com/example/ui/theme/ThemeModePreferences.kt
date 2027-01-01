package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromStorage(value: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

private val Context.themePrefsDataStore by preferencesDataStore(name = "warung_theme_prefs")
private val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")

object ThemeModePreferences {
    fun observeThemeMode(context: Context): Flow<AppThemeMode> =
        context.themePrefsDataStore.data.map { prefs ->
            AppThemeMode.fromStorage(prefs[KEY_THEME_MODE])
        }

    suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
        context.themePrefsDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageKey
        }
    }
}

data class ThemeController(
    val mode: AppThemeMode = AppThemeMode.SYSTEM,
    val isDarkResolved: Boolean = false,
    val onModeChange: (AppThemeMode) -> Unit = {},
)

val LocalThemeController = staticCompositionLocalOf { ThemeController() }
