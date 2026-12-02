package com.alvarez.overhead.data.repository

import com.alvarez.overhead.core.DispatcherProvider
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.map
import com.alvarez.overhead.core.onSuccess
import com.alvarez.overhead.data.cache.AircraftIndex
import com.alvarez.overhead.data.cache.CachePolicy
import com.alvarez.overhead.data.cache.TtlCache
import com.alvarez.overhead.data.mapper.toAircraft
import com.alvarez.overhead.data.mapper.toNearbyAircraft
import com.alvarez.overhead.data.remote.AdsbLolService
import com.alvarez.overhead.data.remote.safeApiCall
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.domain.query.CallsignQuery
import com.alvarez.overhead.domain.repository.AircraftRepository
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/**
 * Aviones de adsb.lol con caché por query (ADR-0004).
 *
 * Para cada query: si la caché tiene un resultado válido, se devuelve **sin llamada de red**; si no, se va
 * a red y se guarda. Los errores no se cachean. En ambos casos se actualiza el [AircraftIndex] del detalle.
 */
@Singleton
class AircraftRepositoryImpl @Inject constructor(
    private val service: AdsbLolService,
    private val index: AircraftIndex,
    private val dispatchers: DispatcherProvider,
    timeSource: TimeSource.WithComparableMarks,
) : AircraftRepository {
    private val nearbyCache = TtlCache<String, List<NearbyAircraft>>(
        ttl = CachePolicy.QUERY_TTL,
        maxEntries = CachePolicy.QUERY_MAX_ENTRIES,
        timeSource = timeSource,
    )
    private val callsignCache = TtlCache<String, List<Aircraft>>(
        ttl = CachePolicy.QUERY_TTL,
        maxEntries = CachePolicy.QUERY_MAX_ENTRIES,
        timeSource = timeSource,
    )

    override suspend fun nearby(area: NearbyArea): Result<List<NearbyAircraft>, DataError> {
        val result = nearbyCache.get(area.cacheKey)?.let { Result.Success(it) } ?: fetchNearby(area)
        return result.onSuccess { index.replaceRadar(it) }
    }

    override suspend fun byCallsign(query: CallsignQuery): Result<List<Aircraft>, DataError> {
        val result = callsignCache.get(query.cacheKey)?.let { Result.Success(it) } ?: fetchByCallsign(query)
        return result.onSuccess { index.replaceSearch(it) }
    }

    override suspend fun getAircraft(hex: String): Result<AircraftSnapshot?, DataError> {
        index.find(hex)?.let { return Result.Success(it) }
        return safeApiCall(dispatchers.io) { service.byHex(hex) }
            .map { response -> response.ac.firstNotNullOfOrNull { it.toAircraft() }?.let { AircraftSnapshot(it) } }
    }

    private suspend fun fetchNearby(area: NearbyArea): Result<List<NearbyAircraft>, DataError> {
        val result = safeApiCall(dispatchers.io) {
            service.nearby(
                lat = area.center.lat.toCoordinate(),
                lon = area.center.lon.toCoordinate(),
                radiusNm = area.radiusNm,
            )
        }
        return result
            .map { response -> response.ac.mapNotNull { it.toNearbyAircraft() } }
            .onSuccess { nearbyCache.put(area.cacheKey, it) }
    }

    private suspend fun fetchByCallsign(query: CallsignQuery): Result<List<Aircraft>, DataError> {
        val result = safeApiCall(dispatchers.io) { service.byCallsign(query.value) }
        return result
            .map { response -> response.ac.mapNotNull { it.toAircraft() } }
            .onSuccess { callsignCache.put(query.cacheKey, it) }
    }

    /** `Locale.ROOT` para que el separador decimal sea siempre un punto, sea cual sea el idioma del móvil. */
    private fun Double.toCoordinate(): String = String.format(Locale.ROOT, "%.2f", this)
}
