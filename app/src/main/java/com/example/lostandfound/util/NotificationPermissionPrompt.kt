/**
 * Header: SharedPreferences-backed object tracking whether the in-app POST_NOTIFICATIONS rationale has already been shown.
 * Exposes hasPrompted/markPrompted so the prompt fires at most once ever, mirroring LocationPermissionPrompt's pattern exactly.
 * Used by HomeScreen to gate its one-time notification-permission-rationale dialog.
 */

package com.example.lostandfound.util

import android.content.Context
import androidx.core.content.edit

private const val PREFS_NAME = "notification_prefs"
private const val KEY_HAS_PROMPTED = "has_prompted_notifications"

/** Tracks whether the in-app POST_NOTIFICATIONS rationale has already been shown once, ever, so
 *  Home only asks on the user's first visit rather than every time the screen appears — mirrors
 *  [LocationPermissionPrompt]'s pattern. */
object NotificationPermissionPrompt {
    fun hasPrompted(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_HAS_PROMPTED, false)

    fun markPrompted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_HAS_PROMPTED, true)
        }
    }
}
