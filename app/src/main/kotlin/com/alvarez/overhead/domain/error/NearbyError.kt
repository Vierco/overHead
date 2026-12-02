package com.alvarez.overhead.domain.error

sealed interface NearbyError {
    data class Location(val error: LocationError) : NearbyError

    data class Data(val error: DataError) : NearbyError
}
