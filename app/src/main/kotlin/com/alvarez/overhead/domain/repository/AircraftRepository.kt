package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.domain.query.CallsignQuery

/**
 * Port de los aviones (adsb.lol). La implementación cachea por query con TTL (ADR-0004) y mantiene el
 * índice en memoria que usa el detalle (SPEC-0002 RN-2).
 */
interface AircraftRepository {
    /** Aviones de la zona, con distancia y rumbo desde su centro. Clave de caché: [NearbyArea.cacheKey]. */
    suspend fun nearby(area: NearbyArea): Result<List<NearbyAircraft>, DataError>

    /** Aviones con ese indicativo exacto. Clave de caché: [CallsignQuery.cacheKey]. */
    suspend fun byCallsign(query: CallsignQuery): Result<List<Aircraft>, DataError>

    /** Avión del índice en memoria o, si no está, de la red. `null` si ya no emite. */
    suspend fun getAircraft(hex: String): Result<AircraftSnapshot?, DataError>
}
