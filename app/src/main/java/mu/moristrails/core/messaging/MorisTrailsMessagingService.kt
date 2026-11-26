package mu.moristrails.core.messaging

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mu.moristrails.MainActivity
import mu.moristrails.R
import mu.moristrails.core.datastore.UserPreferencesRepository

/**
 * Client-side FCM plumbing: token retrieval, a notification channel and
 * user-controlled preferences. Actually sending pushes for trail/hazard
 * updates requires a trusted backend (e.g. a Cloud Function reacting to new
 * HazardReports) which is out of scope for this client project, but the
 * receiving side is fully wired so that piece can be added later.
 */
@AndroidEntryPoint
class MorisTrailsMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // In a production backend this token would be written to the user's
        // Firestore profile so server-side code can target this device.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val notification = message.notification ?: return

        CoroutineScope(Dispatchers.IO).launch {
            val shouldShow = runCatching {
                preferencesRepository.notificationsEnabled.first()
            }.getOrDefault(true)

            if (shouldShow) {
                showNotification(notification.title.orEmpty(), notification.body.orEmpty())
            }
        }
    }

    private fun showNotification(title: String, body: String) {

        createChannel()

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "MorisTrails" })
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Trail updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Hazard alerts, announcements and hike reminders."
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private companion object {
        const val CHANNEL_ID = "trail_updates"
    }
}
