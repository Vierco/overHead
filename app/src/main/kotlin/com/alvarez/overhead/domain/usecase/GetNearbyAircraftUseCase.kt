package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.map
import com.alvarez.overhead.core.mapError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.domain.model.NearbyFlights
import com.alvarez.overhead.domain.repository.AircraftRepository
import com.alvarez.overhead.domain.repository.LocationRepository
import javax.inject.Inject

class GetNearbyAircraftUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val aircraftRepository: AircraftRepository,
) {
    suspend operator fun invoke(): Result<NearbyFlights, NearbyError> {
        val location = when (val result = locationRepository.currentLocation()) {
            is Result.Success -> result.value
            is Result.Failure -> return Result.Failure(NearbyError.Location(result.error))
        }
        val area = NearbyArea.around(location)
        return aircraftRepository.nearby(area)
            .map { flights -> NearbyFlights(area = area, flights = flights.inRadarOf(area)) }
            .mapError { error -> NearbyError.Data(error) }
    }

    private fun List<NearbyAircraft>.inRadarOf(area: NearbyArea): List<NearbyAircraft> =
        filter { it.aircraft.isAirborne && area.contains(it.distanceKm) }
            .distinctBy { it.aircraft.hex }
            .sortedWith(BY_DISTANCE)

    private companion object {
        val BY_DISTANCE = compareBy<NearbyAircraft>({ it.distanceKm }, { it.aircraft.hex })
    }
}
