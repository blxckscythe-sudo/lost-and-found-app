/**
 * Header: Defines the abstraction over user profile documents — create, observe, update, block lists, preference fields, FCM token.
 * Declares the profile CRUD surface the UI layer depends on without knowing about Firestore.
 * Implemented by FirestoreUserRepository and depended on by nearly every screen that reads or edits profile data.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    /**
     * Creates a "users/{uid}" profile document the first time this user is seen, prefilling
     * display name (and photo, for Google) from [user]. No-ops if a profile already exists.
     * Returns the resulting profile either way.
     */
    suspend fun ensureProfileExists(user: AppUser): UserProfile

    /** Live updates for a single user's profile. */
    fun observeProfile(uid: String): Flow<UserProfile?>

    /** One-shot profile lookup, used to attach reporter info when adding an item. */
    suspend fun getProfileOnce(uid: String): UserProfile?

    suspend fun updateDisplayName(uid: String, displayName: String)

    /** Adds [blockedUid] to [uid]'s block list; that user's items then disappear from [uid]'s
     *  Home feed. */
    suspend fun blockUser(uid: String, blockedUid: String)

    /** Removes [blockedUid] from [uid]'s block list. */
    suspend fun unblockUser(uid: String, blockedUid: String)

    /** Generic partial update for the Settings screen's many independent preference controls
     *  (photo URL, search radius, units, visibility, notification toggles) — avoids adding a
     *  near-duplicate single-field setter method for each one. */
    suspend fun updateProfileFields(uid: String, fields: Map<String, Any?>)

    /** Permanently removes the "users/{uid}" document — used by account deletion. */
    suspend fun deleteProfile(uid: String)

    /** Stores this device's current FCM registration token on [uid]'s profile, so Cloud
     *  Functions can push notifications to it. Called on sign-in and whenever
     *  [com.google.firebase.messaging.FirebaseMessagingService.onNewToken] fires. */
    suspend fun updateFcmToken(uid: String, token: String)
}

/** Provides the single, app-wide [UserRepository] instance. */
object UserRepositoryProvider {
    val repository: UserRepository by lazy { FirestoreUserRepository() }
}
