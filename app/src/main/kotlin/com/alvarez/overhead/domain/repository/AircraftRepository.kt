package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.domain.query.CallsignQuery

interface AircraftRepository {
    suspend fun nearby(area: NearbyArea): Result<List<NearbyAircraft>, DataError>

    suspend fun byCallsign(query: CallsignQuery): Result<List<Aircraft>, DataError>

    suspend fun getAircraft(hex: String): Result<AircraftSnapshot?, DataError>
}
