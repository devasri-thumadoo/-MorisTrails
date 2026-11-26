package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.profile.data.DefaultUserProfileRepository
import mu.moristrails.feature.profile.domain.UserProfileRepository
import mu.moristrails.feature.trails.data.DefaultTrailRepository
import mu.moristrails.feature.trails.domain.TrailRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindTrailRepository(
        implementation: DefaultTrailRepository
    ): TrailRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        implementation: DefaultUserProfileRepository
    ): UserProfileRepository
}
