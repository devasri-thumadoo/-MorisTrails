package mu.moristrails.core.weather

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenWeatherApi {

    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): OpenWeatherResponseDto
}

@Serializable
data class OpenWeatherResponseDto(
    val main: OpenWeatherMainDto,
    val weather: List<OpenWeatherConditionDto> = emptyList(),
    val wind: OpenWeatherWindDto? = null
)

@Serializable
data class OpenWeatherMainDto(
    val temp: Double,
    val humidity: Int
)

@Serializable
data class OpenWeatherConditionDto(
    val main: String,
    val description: String
)

@Serializable
data class OpenWeatherWindDto(
    val speed: Double
)
