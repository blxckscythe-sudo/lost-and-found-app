/**
 * Header: Defines the abstraction over Firebase Auth sessions — email/password, Google, and anonymous guest sign-in.
 * Declares in-place upgrade of a guest session to a permanent account, reauthentication, and account deletion.
 * Implemented by FirebaseAuthRepository and depended on by every auth/profile-related ViewModel in the app.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.AppUser
import kotlinx.coroutines.flow.StateFlow

/**
 * Abstraction over Firebase Auth. Sessions are email/password, Google, or a guest (anonymous)
 * session started via [signInAnonymously] — guests can be upgraded to a permanent account
 * in place (same uid, so their prior activity carries over) via [linkCurrentAnonymousUserWithEmail]
 * / [linkCurrentAnonymousUserWithGoogleIdToken].
 */
interface AuthRepository {
    /** The currently signed-in user (including guests), or null when fully signed out. Updates live. */
    val currentUser: StateFlow<AppUser?>

    suspend fun signInWithEmail(email: String, password: String): Result<AppUser>
    suspend fun signUpWithEmail(email: String, password: String): Result<AppUser>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<AppUser>
    fun signOut()

    /** Starts (or returns the existing) guest session — no UI, no credentials. Gives a real
     *  uid so a guest can report items before deciding to register. */
    suspend fun signInAnonymously(): Result<AppUser>

    /** Upgrades the current anonymous session to a permanent email/password account, preserving
     *  the same uid. If [email] is already registered to a different account, falls back to a
     *  plain sign-in with that credential instead (the abandoned guest session's prior activity
     *  simply stays attributed to the old anonymous uid in that rare case). */
    suspend fun linkCurrentAnonymousUserWithEmail(email: String, password: String): Result<AppUser>

    /** Same upgrade path as [linkCurrentAnonymousUserWithEmail], via a Google [idToken] instead. */
    suspend fun linkCurrentAnonymousUserWithGoogleIdToken(idToken: String): Result<AppUser>

    /** True if the signed-in user has an email/password credential (as opposed to Google-only)
     *  — gates whether Settings shows a "Change Password" control or a Google reauth prompt. */
    fun isPasswordAccount(): Boolean

    /** Re-proves identity via the current password — required by Firebase before sensitive
     *  operations (password change, account deletion) if the session isn't "recent." */
    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    /** Re-proves identity via a freshly obtained Google [idToken] (same shape as
     *  [signInWithGoogleIdToken]), for Google-signed-in accounts. */
    suspend fun reauthenticateWithGoogleIdToken(idToken: String): Result<Unit>

    suspend fun updatePassword(newPassword: String): Result<Unit>

    /** Mirrors [displayName] onto the Firebase Auth user record itself (not just the Firestore
     *  profile doc), so [AppUser.displayName] is reliably populated as a fallback wherever a
     *  claimant/reporter name is read — e.g. if a Firestore profile lookup is momentarily
     *  unavailable — instead of silently falling through to "Anonymous". */
    suspend fun updateAuthDisplayName(displayName: String): Result<Unit>

    /** Permanently deletes the Firebase Auth account. Caller is responsible for deleting the
     *  user's Firestore data first. */
    suspend fun deleteCurrentUser(): Result<Unit>
}

/** Provides the single, app-wide [AuthRepository] instance. */
object AuthRepositoryProvider {
    val repository: AuthRepository by lazy { FirebaseAuthRepository() }
}
