/**
 * Header: Firestore-backed implementation of UserRepository, reading/writing "users/{uid}" profile documents.
 * Handles default-name creation on first sign-in, block lists, preference fields, and a merge-based FCM token update.
 * The single source of truth for UserProfile data consumed across Profile, Settings, Home, and claim/report flows.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.UserProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val USERS_COLLECTION = "users"

/** Firestore-backed [UserRepository], reading/writing "users/{uid}" profile documents. */
class FirestoreUserRepository : UserRepository {

    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection(USERS_COLLECTION)

    override suspend fun ensureProfileExists(user: AppUser): UserProfile {
        val docRef = usersCollection.document(user.uid)
        val existing = docRef.get().await().toUserProfile()
        if (existing != null) return existing

        // Google prefills name/photo from the account; email sign-in has no display name yet,
        // so fall back to the local part of the email address (before the @); a guest
        // (anonymous) session has neither, and should read as "Guest," not a blank/"User" name.
        val defaultName = when {
            user.isAnonymous -> "Guest"
            else -> user.displayName.ifBlank { user.email.substringBefore("@").ifBlank { "User" } }
        }
        val profile = UserProfile(
            uid = user.uid,
            displayName = defaultName,
            email = user.email,
            photoUrl = user.photoUrl
        )
        docRef.set(profile.toFirestoreMap()).await()
        return profile
    }

    override fun observeProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val registration = usersCollection.document(uid).addSnapshotListener { snapshot, _ ->
            trySend(snapshot?.toUserProfile())
        }
        awaitClose { registration.remove() }
    }

    override suspend fun getProfileOnce(uid: String): UserProfile? {
        if (uid.isBlank()) return null
        return usersCollection.document(uid).get().await().toUserProfile()
    }

    override suspend fun updateDisplayName(uid: String, displayName: String) {
        usersCollection.document(uid).update("displayName", displayName).await()
    }

    override suspend fun blockUser(uid: String, blockedUid: String) {
        usersCollection.document(uid).update("blockedUids", FieldValue.arrayUnion(blockedUid)).await()
    }

    override suspend fun unblockUser(uid: String, blockedUid: String) {
        usersCollection.document(uid).update("blockedUids", FieldValue.arrayRemove(blockedUid)).await()
    }

    override suspend fun updateProfileFields(uid: String, fields: Map<String, Any?>) {
        usersCollection.document(uid).update(fields).await()
    }

    override suspend fun deleteProfile(uid: String) {
        usersCollection.document(uid).delete().await()
    }

    override suspend fun updateFcmToken(uid: String, token: String) {
        // Merge-set rather than update() — onNewToken can fire before ensureProfileExists has
        // created the document (e.g. right after a fresh sign-in), and this must not fail then.
        usersCollection.document(uid).set(mapOf("fcmToken" to token), SetOptions.merge()).await()
    }
}

/** Full field set written whenever a profile is created or fully overwritten. */
private fun UserProfile.toFirestoreMap(): Map<String, Any?> = mapOf(
    "displayName" to displayName,
    "email" to email,
    "photoUrl" to photoUrl,
    "blockedUids" to blockedUids,
    "firstName" to firstName,
    "lastName" to lastName,
    "phoneNumber" to phoneNumber,
    "searchRadiusKm" to searchRadiusKm,
    "useMetricUnits" to useMetricUnits,
    "isProfilePublic" to isProfilePublic,
    "notifyNewMatches" to notifyNewMatches,
    "notifyMessages" to notifyMessages,
    "notifyItemStatusUpdates" to notifyItemStatusUpdates,
    "notifyPushEnabled" to notifyPushEnabled,
    "notifyEmailEnabled" to notifyEmailEnabled,
    "notifySoundVibration" to notifySoundVibration,
    "fcmToken" to fcmToken
)

/** Parses a Firestore document into a [UserProfile], or null if the document doesn't exist. */
private fun DocumentSnapshot.toUserProfile(): UserProfile? {
    if (!exists()) return null
    return UserProfile(
        uid = id,
        displayName = getString("displayName") ?: "",
        email = getString("email") ?: "",
        photoUrl = getString("photoUrl"),
        blockedUids = (get("blockedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        firstName = getString("firstName") ?: "",
        lastName = getString("lastName") ?: "",
        phoneNumber = getString("phoneNumber") ?: "",
        searchRadiusKm = getLong("searchRadiusKm")?.toInt() ?: 10,
        useMetricUnits = getBoolean("useMetricUnits") ?: true,
        isProfilePublic = getBoolean("isProfilePublic") ?: true,
        notifyNewMatches = getBoolean("notifyNewMatches") ?: true,
        notifyMessages = getBoolean("notifyMessages") ?: true,
        notifyItemStatusUpdates = getBoolean("notifyItemStatusUpdates") ?: true,
        notifyPushEnabled = getBoolean("notifyPushEnabled") ?: true,
        notifyEmailEnabled = getBoolean("notifyEmailEnabled") ?: true,
        notifySoundVibration = getBoolean("notifySoundVibration") ?: true,
        fcmToken = getString("fcmToken")
    )
}
