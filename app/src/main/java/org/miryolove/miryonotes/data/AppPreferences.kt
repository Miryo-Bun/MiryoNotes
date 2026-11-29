package org.miryolove.miryonotes.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    fun next(): ThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }

    companion object {
        fun fromKey(key: String?): ThemeMode = values().firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * Local preferences: theme choice only. Backed by DataStore; no accounts, no cloud.
 *
 * Settings written by MiryoNotes 1.0.0 (SharedPreferences) are migrated on first start, so
 * users keep their theme after the update. The legacy file is only read for that migration
 * and is kept as a synchronous mirror so the theme is applied without a visible flash.
 */
private val Context.miryoSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "miryonotes_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class AppPreferences(context: Context) {

    private val appContext = context.applicationContext
    private val dataStore = appContext.miryoSettingsDataStore
    private val legacy = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(legacy.getString(KEY_THEME, null)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    init {
        scope.launch {
            runCatching { migrateLegacyValue() }
            dataStore.data.collect { prefs ->
                val stored = prefs[themeKey] ?: return@collect
                _themeMode.value = ThemeMode.fromKey(stored)
                if (legacy.getString(KEY_THEME, null) != stored) {
                    legacy.edit().putString(KEY_THEME, stored).apply()
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        legacy.edit().putString(KEY_THEME, mode.key).apply()
        scope.launch {
            runCatching { dataStore.edit { prefs -> prefs[themeKey] = mode.key } }
        }
    }

    private suspend fun migrateLegacyValue() {
        val current = dataStore.data.first()
        if (current.contains(themeKey)) return
        val legacyValue = legacy.getString(KEY_THEME, null) ?: return
        dataStore.edit { prefs -> prefs[themeKey] = legacyValue }
    }

    private companion object {
        const val LEGACY_PREFS_NAME = "miryonotes_prefs"
        val themeKey = stringPreferencesKey("theme_mode")
        const val KEY_THEME = "theme_mode"
    }
}
