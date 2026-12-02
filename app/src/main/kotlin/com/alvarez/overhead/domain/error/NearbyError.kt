package com.alvarez.overhead.domain.error

/** Fallo del radar: o no hay ubicación o falla la consulta de la zona. */
sealed interface NearbyError {
    data class Location(val error: LocationError) : NearbyError

    data class Data(val error: DataError) : NearbyError
}
