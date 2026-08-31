/**
 * Header: SharedPreferences-backed object tracking, per-uid, whether an account has already been offered the phone-number prompt.
 * Keyed per-uid (unlike LocationPermissionPrompt's per-device tracking) since it's meaningful per-account.
 * Used by SignInViewModel/SignInScreen to show PhoneNumberPromptDialog once per account after a fresh Google sign-in.
 */

package com.example.lostandfound.util

import android.content.Context
import androidx.core.content.edit

private const val PREFS_NAME = "phone_prompt_prefs"

/** Tracks whether a given account has already been offered the optional "add your phone
 *  number" prompt after a Google sign-in, so it's shown once per account rather than every
 *  sign-in. Keyed per-uid (unlike [LocationPermissionPrompt], which is per-device) since it's
 *  meaningful per-account. */
object PhonePromptPreference {
    fun hasPrompted(context: Context, uid: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(uid, false)

    fun markPrompted(context: Context, uid: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(uid, true)
        }
    }
}
