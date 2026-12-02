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

/**
 * Aviones en vuelo alrededor del usuario (SPEC-0001, modo radar).
 *
 * 1. Obtiene la ubicación. Si falla, no consulta la red.
 * 2. La convierte en la zona redondeada, que es la query y la clave de caché (RN-1).
 * 3. Se queda con los aviones en vuelo dentro del radio (RN-2 y RN-3), sin duplicados y ordenados por
 *    distancia (RN-9).
 * 4. Devuelve también la zona consultada, cuyo centro muestra la cabecera.
 */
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
