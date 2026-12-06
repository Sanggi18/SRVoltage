// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

data class SettingsState(
    val themeMode: ThemeMode,
    val languageCode: String?,
    val notificationEnabled: Boolean,
    val rootEnabled: Boolean
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(
        SettingsState(
            themeMode = loadThemeMode(),
            languageCode = prefs.getString("app_language", null),
            notificationEnabled = prefs.getBoolean("notification_enabled", false),
            rootEnabled = prefs.getBoolean("root_enabled", false)
        )
    )
    val settings: StateFlow<SettingsState> = _settings.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setLanguage(code: String?) {
        if (code == null) prefs.edit().remove("app_language").apply()
        else prefs.edit().putString("app_language", code).apply()
        _settings.value = _settings.value.copy(languageCode = code)
    }

    fun setNotificationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notification_enabled", enabled).apply()
        _settings.value = _settings.value.copy(notificationEnabled = enabled)
    }

    fun setRootEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("root_enabled", enabled).apply()
        _settings.value = _settings.value.copy(rootEnabled = enabled)
    }

    private fun loadThemeMode(): ThemeMode {
        return try {
            ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            ThemeMode.SYSTEM
        }
    }
}
