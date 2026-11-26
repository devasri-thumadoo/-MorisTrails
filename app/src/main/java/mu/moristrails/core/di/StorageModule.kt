package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.storage.data.DefaultStorageRepository
import mu.moristrails.feature.storage.domain.StorageRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageModule {

    @Binds
    @Singleton
    abstract fun bindStorageRepository(
        implementation: DefaultStorageRepository
    ): StorageRepository
}
