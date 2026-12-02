package com.alvarez.overhead.data.cache

import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.model.NearbyAircraft
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AircraftIndex @Inject constructor() {
    private val mutex = Mutex()
    private var radar: Map<String, AircraftSnapshot> = emptyMap()
    private var search: Map<String, AircraftSnapshot> = emptyMap()

    suspend fun replaceRadar(flights: List<NearbyAircraft>) {
        val snapshots = flights.associate { it.aircraft.hex to AircraftSnapshot(it.aircraft, it.distanceKm) }
        mutex.withLock { radar = snapshots }
    }

    suspend fun replaceSearch(flights: List<Aircraft>) {
        val snapshots = flights.associate { it.hex to AircraftSnapshot(it) }
        mutex.withLock { search = snapshots }
    }

    suspend fun find(hex: String): AircraftSnapshot? = mutex.withLock { radar[hex] ?: search[hex] }
}
