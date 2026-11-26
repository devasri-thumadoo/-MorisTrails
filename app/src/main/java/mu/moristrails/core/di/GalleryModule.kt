package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.gallery.data.DefaultGalleryRepository
import mu.moristrails.feature.gallery.domain.GalleryRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class GalleryModule {

    @Binds
    @Singleton
    abstract fun bindGalleryRepository(
        implementation: DefaultGalleryRepository
    ): GalleryRepository
}
