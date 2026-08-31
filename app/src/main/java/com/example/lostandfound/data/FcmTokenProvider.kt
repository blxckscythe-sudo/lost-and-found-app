/**
 * Header: Abstraction for fetching this device's current FCM registration token via FirebaseMessaging.
 * Returns null on failure so callers can treat a missing token as retryable rather than fatal.
 * Used by HomeViewModel to register this device for push notifications on the user's profile.
 */

package com.example.lostandfound.data

import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

/** Abstraction over fetching this device's current FCM registration token, mirroring
 *  [DeviceLocationProvider]'s pattern so callers (HomeViewModel) stay unit-testable without
 *  touching real Firebase. */
interface FcmTokenProvider {
    /** Null if the token couldn't be fetched (no network, Play services unavailable, etc.) —
     *  callers should treat this as "try again later," not an error. */
    suspend fun getToken(): String?
}

/** [FirebaseMessaging]-backed [FcmTokenProvider]. */
class FirebaseFcmTokenProvider : FcmTokenProvider {
    override suspend fun getToken(): String? =
        runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
}

/** Provides the single, app-wide [FcmTokenProvider] instance. */
object FcmTokenProviderProvider {
    val provider: FcmTokenProvider by lazy { FirebaseFcmTokenProvider() }
}
