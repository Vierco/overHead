package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.map
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.query.CallsignQuery
import com.alvarez.overhead.domain.repository.AircraftRepository
import javax.inject.Inject

class SearchFlightUseCase @Inject constructor(private val aircraftRepository: AircraftRepository) {
    suspend operator fun invoke(query: CallsignQuery): Result<List<Aircraft>, DataError> {
        val exact = aircraftRepository.byCallsign(query)
        val padded = query.zeroPadded()
        val result = if (padded != null && exact.isEmptySuccess()) aircraftRepository.byCallsign(padded) else exact
        return result.map { flights -> flights.asSearchResults() }
    }

    private fun Result<List<Aircraft>, DataError>.isEmptySuccess(): Boolean = this is Result.Success && value.isEmpty()

    private fun List<Aircraft>.asSearchResults(): List<Aircraft> = filter { it.isAirborne }
        .distinctBy { it.hex }
        .sortedWith(BY_CALLSIGN)

    private companion object {
        val BY_CALLSIGN = compareBy<Aircraft, String?>(nullsLast()) { it.callsign }.thenBy { it.hex }
    }
}
