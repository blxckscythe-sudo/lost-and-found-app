/**
 * Header: Application subclass that configures Firestore's persistent disk cache before first use.
 * Holds a static Application instance for local-only singletons (theme, network, location) not tied to an Activity lifecycle, and creates the claims notification channel.
 * Runs once at process start, ahead of any repository touching FirebaseFirestore.getInstance().
 */

package com.example.lostandfound

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.content.getSystemService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

/**
 * Explicitly configures Firestore's disk cache before any repository touches
 * [FirebaseFirestore.getInstance] (settings must be set before first use), provides a
 * [Context]-holding singleton for the small local-only repositories (theme preference, network
 * status, device location) that need one but aren't tied to any Activity lifecycle, and creates
 * the notification channel claim push notifications post to (required before the first
 * notification on API 26+, or it's silently dropped).
 */
class LostAndFoundApplication : Application() {

    companion object {
        lateinit var instance: LostAndFoundApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                getString(R.string.default_notification_channel_id),
                "Claims",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "New claims on your items, and updates on claims you've submitted"
            }
            getSystemService<NotificationManager>()?.createNotificationChannel(channel)
        }
    }
}
