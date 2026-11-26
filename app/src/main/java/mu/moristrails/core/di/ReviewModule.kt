package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import mu.moristrails.feature.reviews.data.DefaultReviewRepository
import mu.moristrails.feature.reviews.domain.ReviewRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class ReviewModule {

    @Binds
    @Singleton
    abstract fun bindReviewRepository(
        implementation: DefaultReviewRepository
    ): ReviewRepository
}
