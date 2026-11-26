package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.hikes.data.DefaultCompletedHikeRepository
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class CompletedHikeModule {

    @Binds
    @Singleton
    abstract fun bindCompletedHikeRepository(
        implementation: DefaultCompletedHikeRepository
    ): CompletedHikeRepository
}