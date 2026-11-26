package mu.moristrails.feature.weather.data

import javax.inject.Inject
import javax.inject.Singleton
import mu.moristrails.BuildConfig
import mu.moristrails.core.database.WeatherCacheDao
import mu.moristrails.core.database.WeatherCacheEntity
import mu.moristrails.core.weather.OpenWeatherApi
import mu.moristrails.feature.weather.domain.TrailWeather
import mu.moristrails.feature.weather.domain.WeatherRepository

/**
 * A failed weather fetch must never make Trail Details unusable: on any
 * network/API error this falls back to the last cached reading (marked
 * stale) instead of propagating the failure to the UI, unless there is no
 * cache at all yet.
 */
@Singleton
class DefaultWeatherRepository @Inject constructor(
    private val api: OpenWeatherApi,
    private val cacheDao: WeatherCacheDao
) : WeatherRepository {

    override suspend fun getWeather(
        trailId: String,
        latitude: Double,
        longitude: Double
    ): Result<TrailWeather> {

        if (BuildConfig.OPENWEATHER_API_KEY.isBlank()) {
            return cachedOrFailure(trailId, "No OpenWeatherMap API key configured.")
        }

        return runCatching {
            api.getCurrentWeather(
                latitude = latitude,
                longitude = longitude,
                apiKey = BuildConfig.OPENWEATHER_API_KEY
            )
        }
            .mapCatching { response ->
                val weather = TrailWeather(
                    temperatureC = response.main.temp,
                    condition = response.weather.firstOrNull()?.description
                        ?.replaceFirstChar { it.uppercase() }
                        ?: "Unknown",
                    humidityPercent = response.main.humidity,
                    windSpeedKmh = (response.wind?.speed ?: 0.0) * 3.6,
                    rainProbabilityPercent = 0,
                    fetchedAt = System.currentTimeMillis(),
                    isStale = false
                )

                cacheDao.upsert(
                    WeatherCacheEntity(
                        trailId = trailId,
                        temperatureC = weather.temperatureC,
                        condition = weather.condition,
                        humidityPercent = weather.humidityPercent,
                        windSpeedKmh = weather.windSpeedKmh,
                        rainProbabilityPercent = weather.rainProbabilityPercent,
                        fetchedAt = weather.fetchedAt
                    )
                )

                weather
            }
            .recoverCatching {
                cachedOrFailure(trailId, "Weather is currently unavailable.").getOrThrow()
            }
    }

    private suspend fun cachedOrFailure(trailId: String, message: String): Result<TrailWeather> {
        val cached = cacheDao.get(trailId) ?: return Result.failure(IllegalStateException(message))
        return Result.success(
            TrailWeather(
                temperatureC = cached.temperatureC,
                condition = cached.condition,
                humidityPercent = cached.humidityPercent,
                windSpeedKmh = cached.windSpeedKmh,
                rainProbabilityPercent = cached.rainProbabilityPercent,
                fetchedAt = cached.fetchedAt,
                isStale = true
            )
        )
    }
}
