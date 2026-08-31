/**
 * Header: SharedPreferences-backed object that persists the user's Light/Dark/System theme override locally.
 * Available synchronously at app start with no Firestore round trip, avoiding a flash-of-wrong-theme on a cold, offline launch.
 * Backs ThemeModeRepository, which wraps this as a StateFlow<ThemeMode> for the rest of the app.
 */

package com.example.lostandfound.util

import android.content.Context
import androidx.core.content.edit
import com.example.lostandfound.ui.theme.ThemeMode

private const val PREFS_NAME = "theme_prefs"
private const val KEY_MODE = "mode"

/** Persists the user's Light/Dark/System override locally so it's available synchronously at
 *  app start — no Firestore round trip, so there's no flash-of-wrong-theme on a cold, offline
 *  launch. */
object ThemePreference {
    fun get(context: Context): ThemeMode {
        val stored = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        return stored?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.System
    }

    fun set(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_MODE, mode.name)
        }
    }
}
