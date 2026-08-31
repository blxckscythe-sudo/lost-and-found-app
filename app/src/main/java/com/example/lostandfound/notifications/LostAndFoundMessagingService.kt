/**
 * Header: FirebaseMessagingService that persists rotated FCM tokens to the user's profile.
 * Builds and posts local notifications for incoming data-only claim messages, attaching an item-id deep link for tap handling.
 * The item id is read back by MainActivity when the notification is tapped, via the shared EXTRA_NOTIFICATION_ITEM_ID intent extra.
 */

package com.example.lostandfound.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.lostandfound.MainActivity
import com.example.lostandfound.R
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.UserRepositoryProvider
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Intent extra carrying the item id to open — read by MainActivity when a notification is
 *  tapped. Shared between this service (writer) and MainActivity (reader). */
const val EXTRA_NOTIFICATION_ITEM_ID = "itemId"

/**
 * Receives both FCM token rotation and incoming messages. The two claim-related Cloud Functions
 * (see functions/src/index.ts) always send data-only messages (no "notification" block), so
 * [onMessageReceived] fires here regardless of whether the app is foregrounded or backgrounded,
 * and we build the notification ourselves — the only way to attach the item id deep link to its
 * tap action.
 */
class LostAndFoundMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Called whenever FCM (re)assigns this device a token — on first install, after the app
     *  data is cleared, after an app restore, and periodically for security rotation. Firebase's
     *  documented best practice is to persist the new token immediately each time this fires. */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = AuthRepositoryProvider.repository.currentUser.value?.uid ?: return
        serviceScope.launch {
            runCatching { UserRepositoryProvider.repository.updateFcmToken(uid, token) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = data["title"] ?: return
        val body = data["body"].orEmpty()
        val itemId = data["itemId"]

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            // Declined or not yet requested — posting anyway would throw on API 33+.
            return
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            itemId?.let { putExtra(EXTRA_NOTIFICATION_ITEM_ID, it) }
        }
        // itemId's hash as both the request code and notification id: distinct items get
        // distinct notifications, repeats for the same item collapse into one instead of
        // stacking, and there's no shared mutable counter to coordinate across instances.
        val notificationId = itemId?.hashCode() ?: System.currentTimeMillis().toInt()
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, getString(R.string.default_notification_channel_id))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(this).notify(notificationId, notification)
    }
}
