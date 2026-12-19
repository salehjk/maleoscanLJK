package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.omr.OmrThresholds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.maleoPrefsDataStore by preferencesDataStore(name = "maleo_scan_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val thresholds: OmrThresholds = OmrThresholds()
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FILL_THRESHOLD = floatPreferencesKey("fill_threshold")
        val DOUBTFUL_THRESHOLD = floatPreferencesKey("doubtful_threshold")
        val DOUBLE_THRESHOLD = floatPreferencesKey("double_threshold")
    }

    val settingsFlow: Flow<AppSettings> = context.maleoPrefsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        val defaults = OmrThresholds()
        AppSettings(
            themeMode = theme,
            thresholds = OmrThresholds(
                fillThreshold = prefs[Keys.FILL_THRESHOLD] ?: defaults.fillThreshold,
                doubtfulThreshold = prefs[Keys.DOUBTFUL_THRESHOLD] ?: defaults.doubtfulThreshold,
                doubleMarkThreshold = prefs[Keys.DOUBLE_THRESHOLD] ?: defaults.doubleMarkThreshold
            )
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.maleoPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateThresholds(thresholds: OmrThresholds) {
        context.maleoPrefsDataStore.edit {
            it[Keys.FILL_THRESHOLD] = thresholds.fillThreshold
            it[Keys.DOUBTFUL_THRESHOLD] = thresholds.doubtfulThreshold
            it[Keys.DOUBLE_THRESHOLD] = thresholds.doubleMarkThreshold
        }
    }
}
