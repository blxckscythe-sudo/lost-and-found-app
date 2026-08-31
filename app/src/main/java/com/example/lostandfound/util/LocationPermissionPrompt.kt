/**
 * Header: SharedPreferences-backed object tracking whether the in-app location permission rationale has already been shown.
 * Exposes hasPrompted/markPrompted so the prompt fires at most once ever, not on every screen visit.
 * Used by HomeScreen to gate its one-time location-rationale dialog.
 */

package com.example.lostandfound.util

import android.content.Context
import androidx.core.content.edit

private const val PREFS_NAME = "location_prefs"
private const val KEY_HAS_PROMPTED = "has_prompted_location"

/** Tracks whether the in-app location rationale has already been shown once, ever, so Home
 *  only asks on the user's first visit rather than every time the screen appears. */
object LocationPermissionPrompt {
    fun hasPrompted(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_HAS_PROMPTED, false)

    fun markPrompted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_HAS_PROMPTED, true)
        }
    }
}
