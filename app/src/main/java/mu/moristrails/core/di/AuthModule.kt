package mu.moristrails.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mu.moristrails.feature.auth.data.DefaultAuthRepository
import mu.moristrails.feature.auth.domain.AuthRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {
    @Binds abstract fun bindAuthRepository(implementation: DefaultAuthRepository): AuthRepository
}
