package com.skanui.scanner.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val vibrate: Boolean = true,
    val sound: Boolean = false,
    val autoCopy: Boolean = false,
    val saveHistory: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
)

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putBoolean(KEY_VIBRATE, next.vibrate)
            .putBoolean(KEY_SOUND, next.sound)
            .putBoolean(KEY_AUTO_COPY, next.autoCopy)
            .putBoolean(KEY_SAVE_HISTORY, next.saveHistory)
            .putString(KEY_THEME, next.theme.name)
            .apply()
    }

    private fun read(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            vibrate = prefs.getBoolean(KEY_VIBRATE, defaults.vibrate),
            sound = prefs.getBoolean(KEY_SOUND, defaults.sound),
            autoCopy = prefs.getBoolean(KEY_AUTO_COPY, defaults.autoCopy),
            saveHistory = prefs.getBoolean(KEY_SAVE_HISTORY, defaults.saveHistory),
            theme = prefs.getString(KEY_THEME, null)
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: defaults.theme,
        )
    }

    private companion object {
        const val KEY_VIBRATE = "vibrate"
        const val KEY_SOUND = "sound"
        const val KEY_AUTO_COPY = "auto_copy"
        const val KEY_SAVE_HISTORY = "save_history"
        const val KEY_THEME = "theme"
    }
}
