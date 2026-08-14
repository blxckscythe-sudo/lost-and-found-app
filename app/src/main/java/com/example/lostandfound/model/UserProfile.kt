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
    // Not SMS-verified — just a convenience default for the per-item contact-phone field.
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
    val notifySoundVibration: Boolean = true
)
