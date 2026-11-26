package mu.moristrails.core.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import mu.moristrails.MainActivity
import mu.moristrails.R
import mu.moristrails.core.datastore.UserPreferencesRepository
import mu.moristrails.feature.calendar.domain.PlannedHikeRepository
import mu.moristrails.feature.trails.domain.TrailRepository
import mu.moristrails.feature.weather.domain.WeatherRepository

private val POOR_WEATHER_KEYWORDS = listOf("rain", "storm", "thunder", "drizzle", "flood")

/**
 * Fires the morning of a planned hike. Posts a reminder notification, and if the
 * live weather reading for that trail looks like rain/storm, a second high-priority
 * warning notification so the user can reconsider before setting off.
 */
@HiltWorker
class HikeReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val plannedHikeRepository: PlannedHikeRepository,
    private val trailRepository: TrailRepository,
    private val weatherRepository: WeatherRepository,
    private val preferencesRepository: UserPreferencesRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val plannedHikeId = inputData.getString(KEY_PLANNED_HIKE_ID) ?: return Result.failure()

        return runCatching {
            val notificationsEnabled = preferencesRepository.notificationsEnabled.first()
            if (!notificationsEnabled) return@runCatching Result.success()

            val plannedHike = plannedHikeRepository.getById(plannedHikeId)
                ?: return@runCatching Result.success()

            val trail = trailRepository.getTrail(plannedHike.trailId)

            createChannel()

            postNotification(
                id = plannedHikeId.hashCode(),
                title = "Hike day: ${plannedHike.trailName}",
                body = "Today's the day you planned to hike ${plannedHike.trailName}. Have a great, safe hike!",
                highPriority = false
            )

            if (trail != null) {
                val weather = weatherRepository.getWeather(trail.id, trail.latitude, trail.longitude).getOrNull()
                val condition = weather?.condition?.lowercase().orEmpty()
                val looksBad = POOR_WEATHER_KEYWORDS.any { condition.contains(it) }

                if (looksBad) {
                    postNotification(
                        id = (plannedHikeId + "_weather").hashCode(),
                        title = "Weather warning for ${plannedHike.trailName}",
                        body = "Poor conditions expected today (${weather?.condition}). Consider rescheduling or taking extra precautions.",
                        highPriority = true
                    )
                }
            }

            Result.success()
        }.getOrElse { Result.retry() }
    }

    private fun postNotification(id: Int, title: String, body: String, highPriority: Boolean) {
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, if (highPriority) WEATHER_CHANNEL_ID else CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(id, notification)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Hike reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Reminders for hikes you've planned on the calendar."
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(WEATHER_CHANNEL_ID, "Hike weather warnings", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Warns you when poor weather is expected on a planned hike day."
            }
        )
    }

    companion object {
        const val KEY_PLANNED_HIKE_ID = "planned_hike_id"
        const val CHANNEL_ID = "hike_reminders"
        const val WEATHER_CHANNEL_ID = "hike_weather_warnings"

        fun uniqueWorkName(plannedHikeId: String) = "hike_reminder_$plannedHikeId"
    }
}
