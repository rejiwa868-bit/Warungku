package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.WarungApp
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeController
import com.example.ui.theme.ThemeModePreferences
import com.example.ui.theme.WarungKuTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val themeMode by ThemeModePreferences
                .observeThemeMode(applicationContext)
                .collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val systemDark = isSystemInDarkTheme()
            val isDarkResolved = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val scope = rememberCoroutineScope()
            val controller = ThemeController(
                mode = themeMode,
                isDarkResolved = isDarkResolved,
                onModeChange = { nextMode ->
                    scope.launch {
                        ThemeModePreferences.setThemeMode(applicationContext, nextMode)
                    }
                },
            )
            CompositionLocalProvider(LocalThemeController provides controller) {
                WarungKuTheme(darkTheme = isDarkResolved) {
                    WarungApp()
                }
            }
        }
    }
}
