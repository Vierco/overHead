package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.LocationError
import com.alvarez.overhead.domain.model.GeoPoint

interface LocationRepository {
    suspend fun currentLocation(): Result<GeoPoint, LocationError>
}
