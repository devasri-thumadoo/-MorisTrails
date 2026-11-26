package mu.moristrails.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrailEntity::class,
        WeatherCacheEntity::class,
        ReviewEntity::class,
        HazardEntity::class,
        PlannedHikeEntity::class,
        HikePhotoEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trailDao(): TrailDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun reviewDao(): ReviewDao
    abstract fun hazardDao(): HazardDao
    abstract fun plannedHikeDao(): PlannedHikeDao
    abstract fun hikePhotoDao(): HikePhotoDao
}
