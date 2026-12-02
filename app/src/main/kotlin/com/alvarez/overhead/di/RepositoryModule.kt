package com.alvarez.overhead.di

import com.alvarez.overhead.data.local.DataStoreOnboardingRepository
import com.alvarez.overhead.data.location.FusedLocationRepository
import com.alvarez.overhead.data.repository.AircraftRepositoryImpl
import com.alvarez.overhead.data.repository.PhotoRepositoryImpl
import com.alvarez.overhead.data.repository.RouteRepositoryImpl
import com.alvarez.overhead.domain.repository.AircraftRepository
import com.alvarez.overhead.domain.repository.LocationRepository
import com.alvarez.overhead.domain.repository.OnboardingRepository
import com.alvarez.overhead.domain.repository.PhotoRepository
import com.alvarez.overhead.domain.repository.RouteRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Liga cada port de `domain` con su implementación en `data` (ADR-0002). Los repositorios con caché son
 * `@Singleton` en su propia clase para que la caché sobreviva entre consultas.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindAircraftRepository(impl: AircraftRepositoryImpl): AircraftRepository

    @Binds
    abstract fun bindRouteRepository(impl: RouteRepositoryImpl): RouteRepository

    @Binds
    abstract fun bindPhotoRepository(impl: PhotoRepositoryImpl): PhotoRepository

    @Binds
    abstract fun bindLocationRepository(impl: FusedLocationRepository): LocationRepository

    @Binds
    abstract fun bindOnboardingRepository(impl: DataStoreOnboardingRepository): OnboardingRepository
}
