package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.LocationError
import com.alvarez.overhead.domain.model.GeoPoint

/**
 * Port de la ubicación del usuario (ADR-0007). Domain no conoce Android: la implementación con Play
 * Services vive en `data/location`.
 */
interface LocationRepository {
    /** Una única posición aproximada. Es cancelable: cancelar la corrutina cancela la petición. */
    suspend fun currentLocation(): Result<GeoPoint, LocationError>
}
