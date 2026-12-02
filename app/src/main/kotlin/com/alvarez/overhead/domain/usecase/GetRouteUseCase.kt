package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.query.Callsigns
import com.alvarez.overhead.domain.repository.RouteRepository
import javax.inject.Inject

/**
 * Ruta estimada de un indicativo (SPEC-0001 RN-5 y RN-6, SPEC-0002 RN-4).
 *
 * El indicativo se pasa al formato de la fuente de rutas (sin ceros a la izquierda). Si no es apto para
 * la URL, no hay ruta y no se hace ninguna petición.
 */
class GetRouteUseCase @Inject constructor(private val routeRepository: RouteRepository) {
    suspend operator fun invoke(callsign: String): Result<Route?, DataError> {
        val routeCallsign = Callsigns.toRouteFormat(callsign) ?: return Result.Success(null)
        return routeRepository.getRoute(routeCallsign)
    }
}
