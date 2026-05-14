package com.example.grama.di

import com.example.grama.data.repository.OfflineFirstRouteRepository
import com.example.grama.domain.repository.RouteRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRouteRepository(
        repository: OfflineFirstRouteRepository
    ): RouteRepository
}
