package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.weather.data.DefaultWeatherRepository
import mu.moristrails.feature.weather.domain.WeatherRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class WeatherModule {

    @Binds
    @Singleton
    abstract fun bindWeatherRepository(
        implementation: DefaultWeatherRepository
    ): WeatherRepository
}
