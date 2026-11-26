package mu.moristrails.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.core.database.AppDatabase
import mu.moristrails.core.database.HazardDao
import mu.moristrails.core.database.HikePhotoDao
import mu.moristrails.core.database.PlannedHikeDao
import mu.moristrails.core.database.ReviewDao
import mu.moristrails.core.database.TrailDao
import mu.moristrails.core.database.WeatherCacheDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "moris_trails.db")
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    fun provideTrailDao(database: AppDatabase): TrailDao = database.trailDao()

    @Provides
    fun provideWeatherCacheDao(database: AppDatabase): WeatherCacheDao = database.weatherCacheDao()

    @Provides
    fun provideReviewDao(database: AppDatabase): ReviewDao = database.reviewDao()

    @Provides
    fun provideHazardDao(database: AppDatabase): HazardDao = database.hazardDao()

    @Provides
    fun providePlannedHikeDao(database: AppDatabase): PlannedHikeDao = database.plannedHikeDao()

    @Provides
    fun provideHikePhotoDao(database: AppDatabase): HikePhotoDao = database.hikePhotoDao()
}
