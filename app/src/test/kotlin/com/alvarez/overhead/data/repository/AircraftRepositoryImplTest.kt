package com.alvarez.overhead.data.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.TestDispatcherProvider
import com.alvarez.overhead.data.Fixtures
import com.alvarez.overhead.data.cache.AircraftIndex
import com.alvarez.overhead.data.remote.AdsbLolService
import com.alvarez.overhead.data.remote.dto.AircraftResponseDto
import com.alvarez.overhead.domain.callsignQuery
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.NearbyArea
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class AircraftRepositoryImplTest {
    private val service = mockk<AdsbLolService>()
    private val timeSource = TestTimeSource()
    private val dispatcher = StandardTestDispatcher()
    private val repository = AircraftRepositoryImpl(
        service = service,
        index = AircraftIndex(),
        dispatchers = TestDispatcherProvider(dispatcher),
        timeSource = timeSource,
    )

    private val area = NearbyArea.around(GeoPoint(lat = 40.4719, lon = -3.5626))
    private val pointResponse = Fixtures.decode<AircraftResponseDto>("adsblol/point_madrid.json")
    private val callsignResponse = Fixtures.decode<AircraftResponseDto>("adsblol/callsign_ibe0654.json")
    private val emptyResponse = Fixtures.decode<AircraftResponseDto>("adsblol/empty.json")

    // --- Caché del radar (zona) ---

    @Test
    fun `given a valid cached area when querying again then it does not call the network`() = runTest(dispatcher) {
        // Given
        coEvery { service.nearby(any(), any(), any()) } returns pointResponse
        val first = repository.nearby(area)

        // When
        timeSource += 1.minutes + 59.seconds
        val second = repository.nearby(area)

        // Then
        assertEquals(first, second)
        assertEquals(13, (second as Result.Success).value.size)
        coVerify(exactly = 1) { service.nearby(any(), any(), any()) }
    }

    @Test
    fun `given an expired area when querying again then it goes to the network and updates the cache`() =
        runTest(dispatcher) {
            // Given
            coEvery { service.nearby(any(), any(), any()) } returns pointResponse
            repository.nearby(area)
            coEvery { service.nearby(any(), any(), any()) } returns emptyResponse

            // When
            timeSource += 2.minutes
            val refreshed = repository.nearby(area)
            val cachedAgain = repository.nearby(area)

            // Then
            assertEquals(Result.Success(emptyList()), refreshed)
            assertEquals(refreshed, cachedAgain)
            coVerify(exactly = 2) { service.nearby(any(), any(), any()) }
        }

    @Test
    fun `given two locations in the same rounded zone when querying then they share one request`() =
        runTest(dispatcher) {
            // Given
            coEvery { service.nearby(any(), any(), any()) } returns pointResponse

            // When
            repository.nearby(area)
            repository.nearby(NearbyArea.around(GeoPoint(lat = 40.4731, lon = -3.5598)))

            // Then
            coVerify(exactly = 1) { service.nearby(lat = "40.47", lon = "-3.56", radiusNm = 27) }
        }

    @Test
    fun `given a network error when querying then it is not cached and the next query retries`() = runTest(dispatcher) {
        // Given
        coEvery { service.nearby(any(), any(), any()) } throws UnknownHostException()
        val failed = repository.nearby(area)
        coEvery { service.nearby(any(), any(), any()) } returns pointResponse

        // When
        val retried = repository.nearby(area)

        // Then
        assertEquals(Result.Failure(DataError.NoConnection), failed)
        assertIs<Result.Success<*>>(retried)
        coVerify(exactly = 2) { service.nearby(any(), any(), any()) }
    }

    @Test
    fun `given an empty result when querying again then the empty list is served from cache`() = runTest(dispatcher) {
        // Given
        coEvery { service.nearby(any(), any(), any()) } returns emptyResponse

        // When
        repository.nearby(area)
        val second = repository.nearby(area)

        // Then
        assertEquals(Result.Success(emptyList()), second)
        coVerify(exactly = 1) { service.nearby(any(), any(), any()) }
    }

    // --- Caché de la búsqueda (indicativo) ---

    @Test
    fun `given texts that normalize the same when searching then they share one request`() = runTest(dispatcher) {
        // Given
        coEvery { service.byCallsign("IBE0654") } returns callsignResponse

        // When
        repository.byCallsign(callsignQuery(" ibe 0654 "))
        val second = repository.byCallsign(callsignQuery("IBE0654"))

        // Then
        assertEquals("IBE0654", (second as Result.Success).value.single().callsign)
        coVerify(exactly = 1) { service.byCallsign("IBE0654") }
    }

    @Test
    fun `given an expired search when searching again then it goes to the network`() = runTest(dispatcher) {
        // Given
        coEvery { service.byCallsign("IBE0654") } returns callsignResponse
        repository.byCallsign(callsignQuery("IBE0654"))

        // When
        timeSource += 2.minutes
        repository.byCallsign(callsignQuery("IBE0654"))

        // Then
        coVerify(exactly = 2) { service.byCallsign("IBE0654") }
    }

    // --- Índice del detalle ---

    @Test
    fun `given an aircraft seen by the radar when getting it then it comes from memory with distance`() =
        runTest(dispatcher) {
            // Given
            coEvery { service.nearby(any(), any(), any()) } returns pointResponse
            repository.nearby(area)

            // When
            val snapshot = (repository.getAircraft("348383") as Result.Success).value

            // Then
            assertEquals("IBB8AQ", snapshot?.aircraft?.callsign)
            assertEquals(4.643, requireNotNull(snapshot?.distanceKm), absoluteTolerance = 0.001)
            coVerify(exactly = 0) { service.byHex(any()) }
        }

    @Test
    fun `given an aircraft found by search when getting it then it comes from memory without distance`() =
        runTest(dispatcher) {
            // Given
            coEvery { service.byCallsign("IBE0654") } returns callsignResponse
            repository.byCallsign(callsignQuery("IBE0654"))

            // When
            val snapshot = (repository.getAircraft("347453") as Result.Success).value

            // Then
            assertEquals("IBE0654", snapshot?.aircraft?.callsign)
            assertNull(snapshot?.distanceKm)
            coVerify(exactly = 0) { service.byHex(any()) }
        }

    @Test
    fun `given an aircraft not in memory when getting it then it asks the network by hex`() = runTest(dispatcher) {
        // Given
        coEvery { service.byHex("347453") } returns callsignResponse

        // When
        val snapshot = (repository.getAircraft("347453") as Result.Success).value

        // Then
        assertEquals("IBE0654", snapshot?.aircraft?.callsign)
        coVerify(exactly = 1) { service.byHex("347453") }
    }

    @Test
    fun `given an aircraft that no longer emits when getting it by hex then there is none`() = runTest(dispatcher) {
        // Given
        coEvery { service.byHex("347453") } returns emptyResponse

        // Then
        assertEquals(Result.Success(null), repository.getAircraft("347453"))
    }
}
