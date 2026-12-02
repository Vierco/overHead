package com.alvarez.overhead.data.repository

import com.alvarez.overhead.core.DispatcherProvider
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.map
import com.alvarez.overhead.core.onSuccess
import com.alvarez.overhead.data.cache.CachePolicy
import com.alvarez.overhead.data.cache.TtlCache
import com.alvarez.overhead.data.mapper.toRoute
import com.alvarez.overhead.data.remote.RouteService
import com.alvarez.overhead.data.remote.safeApiCall
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.repository.RouteRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

private const val HTTP_NOT_FOUND = 404
private const val PREFIX_LENGTH = 2
private val NOT_FOUND = Result.Failure(DataError.Server(HTTP_NOT_FOUND))

/**
 * Rutas estimadas con caché de sesión (ADR-0004 §3). Un `404` significa «sin ruta conocida»: no es un
 * error y también se cachea, para no repetir la petición en cada refresco del radar.
 */
@Singleton
class RouteRepositoryImpl @Inject constructor(
    private val service: RouteService,
    private val dispatchers: DispatcherProvider,
    timeSource: TimeSource.WithComparableMarks,
) : RouteRepository {
    private val cache = TtlCache<String, RouteLookup>(
        ttl = CachePolicy.ROUTE_TTL,
        maxEntries = CachePolicy.ROUTE_MAX_ENTRIES,
        timeSource = timeSource,
    )

    override suspend fun getRoute(routeCallsign: String): Result<Route?, DataError> {
        cache.get(routeCallsign)?.let { return Result.Success(it.route) }
        val fetched = safeApiCall(dispatchers.io) {
            service.route(prefix = routeCallsign.take(PREFIX_LENGTH), callsign = routeCallsign)
        }
        val result = if (fetched == NOT_FOUND) Result.Success(null) else fetched.map { it.toRoute() }
        return result.onSuccess { cache.put(routeCallsign, RouteLookup(it)) }
    }

    /** Envoltorio para poder cachear también la ausencia de ruta (`null`). */
    private data class RouteLookup(val route: Route?)
}
