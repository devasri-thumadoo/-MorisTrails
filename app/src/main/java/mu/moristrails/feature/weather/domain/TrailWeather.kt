package mu.moristrails.feature.weather.domain

data class TrailWeather(
    val temperatureC: Double,
    val condition: String,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val rainProbabilityPercent: Int,
    val fetchedAt: Long,
    val isStale: Boolean = false
)

interface WeatherRepository {
    suspend fun getWeather(trailId: String, latitude: Double, longitude: Double): Result<TrailWeather>
}
