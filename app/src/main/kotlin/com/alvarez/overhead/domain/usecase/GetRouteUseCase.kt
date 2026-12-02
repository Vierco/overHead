package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.query.Callsigns
import com.alvarez.overhead.domain.repository.RouteRepository
import javax.inject.Inject

class GetRouteUseCase @Inject constructor(private val routeRepository: RouteRepository) {
    suspend operator fun invoke(callsign: String): Result<Route?, DataError> {
        val routeCallsign = Callsigns.toRouteFormat(callsign) ?: return Result.Success(null)
        return routeRepository.getRoute(routeCallsign)
    }
}
