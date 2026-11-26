package mu.moristrails.feature.hikes.tracking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import mu.moristrails.MainActivity
import mu.moristrails.R

@AndroidEntryPoint
class HikeTrackingService : Service() {

    @Inject
    lateinit var trackingManager: HikeTrackingManager

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        when (intent?.action) {
            ACTION_START -> {
                val trailId = intent.getStringExtra(EXTRA_TRAIL_ID).orEmpty()
                createNotificationChannel()
                startForeground(NOTIFICATION_ID, buildNotification())
                trackingManager.start(trailId)
            }

            ACTION_STOP -> {
                trackingManager.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Hike in progress")
            .setContentText("MorisTrails is recording your route.")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Hike tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows an ongoing notification while a hike is being tracked."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "hike_tracking"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_START = "mu.moristrails.action.START_HIKE"
        private const val ACTION_STOP = "mu.moristrails.action.STOP_HIKE"
        private const val EXTRA_TRAIL_ID = "trailId"

        fun start(context: Context, trailId: String) {
            val intent = Intent(context, HikeTrackingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_TRAIL_ID, trailId)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, HikeTrackingService::class.java)
                .setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
