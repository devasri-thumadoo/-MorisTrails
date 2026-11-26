package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mu.moristrails.feature.favorites.data.DefaultFavoriteRepository
import mu.moristrails.feature.favorites.domain.FavoriteRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FavoriteModule {

    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(
        implementation: DefaultFavoriteRepository
    ): FavoriteRepository
}