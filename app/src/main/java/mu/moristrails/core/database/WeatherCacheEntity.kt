package mu.moristrails.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val trailId: String,
    val temperatureC: Double,
    val condition: String,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val rainProbabilityPercent: Int,
    val fetchedAt: Long
)

@Dao
interface WeatherCacheDao {

    @Query("SELECT * FROM weather_cache WHERE trailId = :trailId LIMIT 1")
    suspend fun get(trailId: String): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeatherCacheEntity)
}
