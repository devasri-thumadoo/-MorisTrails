package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.calendar.data.DefaultPlannedHikeRepository
import mu.moristrails.feature.calendar.domain.PlannedHikeRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class CalendarModule {

    @Binds
    @Singleton
    abstract fun bindPlannedHikeRepository(
        implementation: DefaultPlannedHikeRepository
    ): PlannedHikeRepository
}
