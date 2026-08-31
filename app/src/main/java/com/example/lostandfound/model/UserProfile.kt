/**
 * Header: Data model for a user's editable profile stored in the "users" Firestore collection.
 * Covers identity fields (name, phone, blocked users), display/unit preferences, notification toggles, and the FCM push token.
 * Read/written by FirestoreUserRepository and consumed across Profile, Settings, Home, and item/claim submission flows.
 */

package com.example.lostandfound.model

/** A user's editable profile, stored in the "users" Firestore collection keyed by uid. */
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val blockedUids: List<String> = emptyList(),
    // Collected at registration; old accounts predating these fields simply have them blank.
    val firstName: String = "",
    val lastName: String = "",
    // A convenience default for the per-item contact-phone field, collected at registration or
    // via the post-Google-sign-in prompt. Always unverified — no SMS confirmation step.
    val phoneNumber: String = "",
    // General preferences — not yet tied to real distance calculation (no geocoding), stored
    // for future use.
    val searchRadiusKm: Int = 10,
    val useMetricUnits: Boolean = true,
    // Controls whether displayName or "Anonymous reporter" is stamped onto new/edited items.
    val isProfilePublic: Boolean = true,
    // Notification preferences — UI-only for now, no delivery backend yet.
    val notifyNewMatches: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyItemStatusUpdates: Boolean = true,
    val notifyPushEnabled: Boolean = true,
    val notifyEmailEnabled: Boolean = true,
    val notifySoundVibration: Boolean = true,
    // Current FCM registration token for this user's device, refreshed by
    // LostAndFoundMessagingService.onNewToken whenever it rotates. Cloud Functions read this to
    // push claim notifications. Null until the app has requested notification permission (or on
    // pre-Android-13, until Home has run once) and successfully fetched a token.
    val fcmToken: String? = null
)
