package com.example.data

import android.content.Context

/**
 * Preferencia local para mostrar el tutorial interactivo al abrir la app por primera vez.
 */
class TutorialPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSeenTutorial(): Boolean = prefs.getBoolean(KEY_SEEN_TUTORIAL, false)

    fun setSeenTutorial(seen: Boolean) {
        prefs.edit().putBoolean(KEY_SEEN_TUTORIAL, seen).apply()
    }

    fun hasSeenSectionsTour(): Boolean = prefs.getBoolean(KEY_SEEN_SECTIONS_TOUR, false)

    fun setSeenSectionsTour(seen: Boolean) {
        prefs.edit().putBoolean(KEY_SEEN_SECTIONS_TOUR, seen).apply()
    }

    private companion object {
        const val PREFS_NAME = "vitrina_ui_prefs"
        const val KEY_SEEN_TUTORIAL = "has_seen_interactive_tutorial_v1"
        const val KEY_SEEN_SECTIONS_TOUR = "has_seen_sections_tour_v1"
    }
}
