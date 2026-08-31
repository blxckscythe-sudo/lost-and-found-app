/**
 * Header: Gating helper for registration-required actions on guest/signed-out sessions.
 * Provides isFullyRegistered() to distinguish a real account from a guest, plus RegistrationRequiredDialog to prompt sign-up.
 * Used by Home, Item Detail, and other screens before letting a guest reach an action that needs a permanent account.
 */

package com.example.lostandfound.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.lostandfound.model.AppUser

/** True only for a real, permanent account — false for both a signed-out visitor and a guest
 *  (anonymous) session. Actions that need to persist across sessions or represent the user to
 *  others (My Reports/My Claims, editing a profile, submitting a claim) should check this
 *  before proceeding. */
fun isFullyRegistered(user: AppUser?): Boolean = user != null && !user.isAnonymous

/** Shown in place of navigating when a guest/signed-out user taps a registration-required
 *  action. */
@Composable
fun RegistrationRequiredDialog(show: Boolean, onDismiss: () -> Unit, onRegisterClick: () -> Unit) {
    if (!show) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registration required") },
        text = { Text("Create a free account to continue.") },
        confirmButton = {
            TextButton(onClick = onRegisterClick) { Text("Register") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
