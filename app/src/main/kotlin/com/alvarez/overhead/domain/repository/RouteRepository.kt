package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Route

/** Port de las rutas estimadas (vrs-standing-data.adsb.lol). */
interface RouteRepository {
    /**
     * Ruta del indicativo, ya en el formato de la fuente (SPEC-0001 RN-6). `null` si no hay ruta
     * conocida: un `404` no es un error.
     */
    suspend fun getRoute(routeCallsign: String): Result<Route?, DataError>
}
