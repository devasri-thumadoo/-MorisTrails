package mu.moristrails.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import mu.moristrails.feature.favorites.domain.FavoriteRepository
import mu.moristrails.feature.trails.domain.TrailRepository
import mu.moristrails.feature.weather.domain.WeatherRepository

/**
 * Periodically refreshes the weather cache for the user's favourite trails so
 * that the Weather card on Trail Details still has a recent reading if the
 * device goes offline before the user opens the screen again.
 */
@HiltWorker
class WeatherRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val favoriteRepository: FavoriteRepository,
    private val trailRepository: TrailRepository,
    private val weatherRepository: WeatherRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        return runCatching {
            val favoriteIds = favoriteRepository.observeFavoriteTrailIds().first()
            val trails = trailRepository.observeTrails().first()

            trails
                .filter { it.id in favoriteIds }
                .forEach { trail ->
                    weatherRepository.getWeather(trail.id, trail.latitude, trail.longitude)
                }

            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "weather_refresh"
    }
}
