package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.LocationError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.domain.model.NearbyFlights
import com.alvarez.overhead.domain.nearby
import com.alvarez.overhead.domain.repository.AircraftRepository
import com.alvarez.overhead.domain.repository.LocationRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetNearbyAircraftUseCaseTest {
    private val locationRepository = mockk<LocationRepository>()
    private val aircraftRepository = mockk<AircraftRepository>()
    private val useCase = GetNearbyAircraftUseCase(locationRepository, aircraftRepository)

    private val userLocation = GeoPoint(lat = 40.4719, lon = -3.5626)

    @Test
    fun `given a location when invoked then it queries the rounded area`() = runTest {
        // Given
        coEvery { locationRepository.currentLocation() } returns Result.Success(userLocation)
        coEvery { aircraftRepository.nearby(any()) } returns Result.Success(emptyList())

        // When
        useCase()

        // Then
        coVerify(exactly = 1) { aircraftRepository.nearby(NearbyArea.around(userLocation)) }
    }

    @Test
    fun `given a location when invoked then it returns the rounded area it queried`() = runTest {
        // Given
        coEvery { locationRepository.currentLocation() } returns Result.Success(userLocation)
        coEvery { aircraftRepository.nearby(any()) } returns Result.Success(emptyList())

        // When
        val result = useCase()

        // Then
        assertEquals(NearbyArea.around(userLocation), (result as Result.Success).value.area)
    }

    @Test
    fun `given aircraft on ground or out of range when invoked then only airborne in range remain`() = runTest {
        // Given
        coEvery { locationRepository.currentLocation() } returns Result.Success(userLocation)
        coEvery { aircraftRepository.nearby(any()) } returns Result.Success(
            listOf(
                nearby(hex = "aaaaaa", distanceKm = 5.0, altitude = Altitude.OnGround),
                nearby(hex = "bbbbbb", distanceKm = 51.0),
                nearby(hex = "cccccc", distanceKm = 12.0, altitude = null),
                nearby(hex = "dddddd", distanceKm = 20.0),
            ),
        )

        // When
        val result = useCase()

        // Then
        assertEquals(listOf("dddddd"), result.hexes())
    }

    @Test
    fun `given unsorted and duplicated aircraft when invoked then they are unique and sorted by distance`() = runTest {
        // Given
        coEvery { locationRepository.currentLocation() } returns Result.Success(userLocation)
        coEvery { aircraftRepository.nearby(any()) } returns Result.Success(
            listOf(
                nearby(hex = "cccccc", distanceKm = 30.0),
                nearby(hex = "bbbbbb", distanceKm = 4.2),
                nearby(hex = "aaaaaa", distanceKm = 30.0),
                nearby(hex = "bbbbbb", distanceKm = 4.2),
            ),
        )

        // When
        val result = useCase()

        // Then
        assertEquals(listOf("bbbbbb", "aaaaaa", "cccccc"), result.hexes())
    }

    @Test
    fun `given the location fails when invoked then it returns a location error and skips the network`() = runTest {
        // Given
        coEvery { locationRepository.currentLocation() } returns Result.Failure(LocationError.Disabled)

        // When
        val result = useCase()

        // Then
        assertEquals(Result.Failure(NearbyError.Location(LocationError.Disabled)), result)
        coVerify(exactly = 0) { aircraftRepository.nearby(any()) }
    }

    @Test
    fun `given the aircraft query fails when invoked then it returns a data error`() = runTest {
        // Given
        coEvery { locationRepository.currentLocation() } returns Result.Success(userLocation)
        coEvery { aircraftRepository.nearby(any()) } returns Result.Failure(DataError.RateLimited)

        // When
        val result = useCase()

        // Then
        assertEquals(Result.Failure(NearbyError.Data(DataError.RateLimited)), result)
    }

    private fun Result<NearbyFlights, NearbyError>.hexes(): List<String> =
        (this as Result.Success).value.flights.map { it.aircraft.hex }
}
