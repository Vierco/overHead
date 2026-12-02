package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Route

interface RouteRepository {
    suspend fun getRoute(routeCallsign: String): Result<Route?, DataError>
}
