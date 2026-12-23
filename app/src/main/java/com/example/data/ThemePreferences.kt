package com.example.data

import android.content.Context

enum class AppThemeMode(val wireValue: String, val label: String) {
    SYSTEM("system", "Auto"),
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro");

    companion object {
        fun fromWire(raw: String?): AppThemeMode =
            entries.firstOrNull { it.wireValue == raw } ?: SYSTEM
    }
}

/**
 * Preferencia local para el modo visual (Auto / Claro / Oscuro) del panel de Vitrina.
 */
class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemeMode(): AppThemeMode =
        AppThemeMode.fromWire(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.wireValue))

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.wireValue).apply()
    }

    private companion object {
        const val PREFS_NAME = "vitrina_ui_prefs"
        const val KEY_THEME_MODE = "app_theme_mode_v1"
    }
}
