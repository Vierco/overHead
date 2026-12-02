package com.alvarez.overhead.di

import com.alvarez.overhead.core.DispatcherProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.time.Clock
import javax.inject.Singleton
import kotlin.time.TimeSource

/** Piezas transversales: dispatchers y reloj de las cachés. Los tests las sustituyen sin Hilt. */
@Module
@InstallIn(SingletonComponent::class)
object CoreModule {
    @Provides
    @Singleton
    fun provideDispatchers(): DispatcherProvider = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.IO
    }

    /** Hora local para «Actualizado hh:mm». Inyectada para poder fijarla en los tests. */
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()

    /** Monotónico: la caducidad de la caché no depende de la hora del sistema (ADR-0004). */
    @Provides
    @Singleton
    fun provideTimeSource(): TimeSource.WithComparableMarks = TimeSource.Monotonic
}
