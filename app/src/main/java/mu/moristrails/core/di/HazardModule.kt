package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.hazards.data.DefaultHazardRepository
import mu.moristrails.feature.hazards.domain.HazardRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class HazardModule {

    @Binds
    @Singleton
    abstract fun bindHazardRepository(
        implementation: DefaultHazardRepository
    ): HazardRepository
}
