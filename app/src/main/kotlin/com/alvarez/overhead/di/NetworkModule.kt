package com.alvarez.overhead.di

import com.alvarez.overhead.BuildConfig
import com.alvarez.overhead.data.remote.AdsbLolService
import com.alvarez.overhead.data.remote.PhotoService
import com.alvarez.overhead.data.remote.RouteService
import com.alvarez.overhead.data.remote.UserAgentInterceptor
import com.alvarez.overhead.data.remote.networkJson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Red (ADR-0003): un `OkHttpClient` base con timeouts explícitos y una instancia de Retrofit por host.
 * Las URLs base salen de `BuildConfig`. Solo el cliente de planespotters lleva el User-Agent propio.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val CONNECT_TIMEOUT_S = 10L
    private const val READ_TIMEOUT_S = 15L
    private const val CALL_TIMEOUT_S = 20L
    private const val JSON = "application/json"

    @Provides
    @Singleton
    fun provideJson(): Json = networkJson

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_S, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideAdsbLolService(client: OkHttpClient, json: Json): AdsbLolService =
        retrofit(BuildConfig.ADSBLOL_BASE_URL, client, json).create()

    @Provides
    @Singleton
    fun provideRouteService(client: OkHttpClient, json: Json): RouteService =
        retrofit(BuildConfig.ROUTES_BASE_URL, client, json).create()

    @Provides
    @Singleton
    fun providePhotoService(client: OkHttpClient, json: Json): PhotoService {
        val userAgent = "overHead/${BuildConfig.VERSION_NAME} (+${BuildConfig.CONTACT_URL})"
        // newBuilder() comparte el pool de conexiones y los timeouts del cliente base.
        val photoClient = client.newBuilder().addInterceptor(UserAgentInterceptor(userAgent)).build()
        return retrofit(BuildConfig.PLANESPOTTERS_BASE_URL, photoClient, json).create()
    }

    private fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory(JSON.toMediaType()))
        .build()
}
