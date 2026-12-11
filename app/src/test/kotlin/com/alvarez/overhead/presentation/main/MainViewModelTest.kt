package com.alvarez.overhead.presentation.main

import app.cash.turbine.test
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.aircraft
import com.alvarez.overhead.domain.callsignQuery
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.LocationError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.Airport
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.domain.model.NearbyFlights
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.nearby
import com.alvarez.overhead.domain.query.InvalidReason
import com.alvarez.overhead.domain.usecase.GetNearbyAircraftUseCase
import com.alvarez.overhead.domain.usecase.GetRouteUseCase
import com.alvarez.overhead.domain.usecase.SearchFlightUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val getNearbyAircraft = mockk<GetNearbyAircraftUseCase>()
    private val searchFlight = mockk<SearchFlightUseCase>()
    private val getRoute = mockk<GetRouteUseCase>()
    private val clock = Clock.fixed(Instant.parse("2026-12-02T15:32:00Z"), ZoneOffset.UTC)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { getRoute(any()) } returns Result.Success(null)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = MainViewModel(getNearbyAircraft, searchFlight, getRoute, clock)

    @Test
    fun `given the permission is granted when checked then the radar shows the nearby flights`() = runTest {
        // Given
        coEvery { getNearbyAircraft() } returns nearbyResult(nearby("aaaaaa", 5.0), nearby("bbbbbb", 10.0))
        val viewModel = viewModel()

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceUntilIdle()

        // Then
        val radar = assertIs<RadarState.Success>(viewModel.uiState.value.radar)
        assertEquals(listOf("aaaaaa", "bbbbbb"), radar.flights.map { it.hex })
        assertTrue(radar.flights.first().isHeader)
        assertEquals(LocalTime.of(15, 32), radar.updatedAt)
        assertEquals(GeoPoint(lat = 40.47, lon = -3.56), radar.center)
    }

    @Test
    fun `given no permission when checked then it is required and nothing is queried`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onPermissionChecked(granted = false)
        viewModel.onRefresh()
        advanceUntilIdle()

        // Then
        assertEquals(RadarState.PermissionRequired, viewModel.uiState.value.radar)
        coVerify(exactly = 0) { getNearbyAircraft() }
    }

    @Test
    fun `given a permanent denial when checked again then it stays denied until granted`() = runTest {
        // Given
        coEvery { getNearbyAircraft() } returns nearbyResult()
        val viewModel = viewModel()
        viewModel.onPermissionResult(granted = false, permanentlyDenied = true)

        // When
        viewModel.onPermissionChecked(granted = false)
        advanceUntilIdle()
        val whileDenied = viewModel.uiState.value.radar
        viewModel.onPermissionChecked(granted = true)
        advanceUntilIdle()

        // Then
        assertEquals(RadarState.PermissionDenied, whileDenied)
        assertIs<RadarState.Empty>(viewModel.uiState.value.radar)
        coVerify(exactly = 1) { getNearbyAircraft() }
    }

    @Test
    fun `given the location fails when refreshing then the radar shows the error`() = runTest {
        // Given
        coEvery { getNearbyAircraft() } returns Result.Failure(NearbyError.Location(LocationError.Disabled))
        val viewModel = viewModel()

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceUntilIdle()

        // Then
        assertEquals(RadarState.Error(NearbyError.Location(LocationError.Disabled)), viewModel.uiState.value.radar)
    }

    @Test
    fun `given a slow refresh when a newer one arrives then the old result never reaches the ui`() = runTest {
        // Given: el primer refresco tarda 2 s; el segundo, 100 ms
        var calls = 0
        coEvery { getNearbyAircraft() } coAnswers {
            calls++
            if (calls == 1) {
                delay(2_000)
                nearbyResult(nearby("aaaaaa"))
            } else {
                delay(100)
                nearbyResult(nearby("bbbbbb"))
            }
        }
        val viewModel = viewModel()
        val seen = recordRadarHexes(viewModel)

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceTimeBy(500)
        viewModel.onRefresh()
        advanceUntilIdle()
        advanceTimeBy(5_000)

        // Then
        assertEquals(listOf("bbbbbb"), (viewModel.uiState.value.radar as RadarState.Success).flights.map { it.hex })
        assertTrue(seen.none { "aaaaaa" in it }, "el refresco antiguo llegó a la UI: $seen")
    }

    @Test
    fun `given a list on screen when refreshing then it stays visible with the refreshing indicator`() = runTest {
        // Given
        var calls = 0
        coEvery { getNearbyAircraft() } coAnswers {
            calls++
            if (calls > 1) delay(1_000)
            nearbyResult(nearby("aaaaaa"))
        }
        val viewModel = viewModel()
        viewModel.onPermissionChecked(granted = true)
        advanceUntilIdle()

        // When
        viewModel.onRefresh()
        runCurrent()

        // Then
        val refreshing = assertIs<RadarState.Success>(viewModel.uiState.value.radar)
        assertTrue(refreshing.isRefreshing)
        assertEquals(listOf("aaaaaa"), refreshing.flights.map { it.hex })
        advanceUntilIdle()
        assertEquals(false, (viewModel.uiState.value.radar as RadarState.Success).isRefreshing)
    }

    @Test
    fun `given a known route when the radar loads then the card fills it in`() = runTest {
        // Given
        val route = Route(
            origin = Airport(icao = "LEMD", iata = "MAD", name = null, city = null),
            destination = Airport(icao = "LEBB", iata = "BIO", name = null, city = null),
        )
        coEvery { getNearbyAircraft() } returns nearbyResult(nearby("aaaaaa"))
        coEvery { getRoute("IBE0654") } returns Result.Success(route)
        val viewModel = viewModel()

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceUntilIdle()

        // Then
        val card = (viewModel.uiState.value.radar as RadarState.Success).flights.single()
        assertEquals(RouteUi.Known(origin = "MAD", destination = "BIO"), card.route)
    }

    @Test
    fun `given fast typing when the debounce elapses then only the final text is searched once`() = runTest {
        // Given
        coEvery { searchFlight(any()) } returns Result.Success(listOf(aircraft(callsign = "IBE0654")))
        val viewModel = viewModel()

        // When
        listOf("I", "IB", "IBE", "IBE0", "IBE06", "IBE065", "IBE0654").forEach { text ->
            viewModel.onQueryChange(text)
            advanceTimeBy(100)
        }
        advanceUntilIdle()

        // Then
        assertEquals(MainMode.SEARCH, viewModel.uiState.value.mode)
        assertIs<SearchState.Success>(viewModel.uiState.value.search)
        coVerify(exactly = 1) { searchFlight(any()) }
        coVerify(exactly = 1) { searchFlight(callsignQuery("IBE0654")) }
    }

    @Test
    fun `given the keyboard search action when pressed then it searches without waiting and only once`() = runTest {
        // Given
        coEvery { searchFlight(any()) } returns Result.Success(listOf(aircraft(callsign = "IBE0654")))
        val viewModel = viewModel()

        // When
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        runCurrent()

        // Then: buscó antes de los 300 ms, y el debounce posterior no repite la misma query
        coVerify(exactly = 1) { searchFlight(any()) }
        advanceUntilIdle()
        coVerify(exactly = 1) { searchFlight(any()) }
    }

    @Test
    fun `given a search when it runs then the ui goes from loading to success`() = runTest {
        // Given
        coEvery { searchFlight(any()) } coAnswers {
            delay(100)
            Result.Success(listOf(aircraft(callsign = "IBE0654")))
        }
        val viewModel = viewModel()

        viewModel.uiState.map { it.search }.distinctUntilChanged().test {
            assertEquals(SearchState.Idle, awaitItem())

            // When
            viewModel.onQueryChange("IBE0654")
            viewModel.onSearch()

            // Then
            assertEquals(SearchState.Loading(), awaitItem())
            assertIs<SearchState.Success>(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `given a slow search when a newer one arrives then the old result never reaches the ui`() = runTest {
        // Given: IBE0654 tarda 2 s; VLG1234, 100 ms
        var oldSearchCancelled = false
        coEvery { searchFlight(callsignQuery("IBE0654")) } coAnswers {
            try {
                delay(2_000)
            } catch (e: CancellationException) {
                oldSearchCancelled = true
                throw e
            }
            Result.Success(listOf(aircraft(hex = "aaaaaa", callsign = "IBE0654")))
        }
        coEvery { searchFlight(callsignQuery("VLG1234")) } coAnswers {
            delay(100)
            Result.Success(listOf(aircraft(hex = "bbbbbb", callsign = "VLG1234")))
        }
        val viewModel = viewModel()
        val seen = recordSearchHexes(viewModel)

        // When
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        advanceTimeBy(500)
        viewModel.onQueryChange("VLG1234")
        viewModel.onSearch()
        advanceUntilIdle()
        advanceTimeBy(5_000)

        // Then
        assertEquals(listOf("bbbbbb"), (viewModel.uiState.value.search as SearchState.Success).flights.map { it.hex })
        assertTrue(seen.none { "aaaaaa" in it }, "la búsqueda antigua llegó a la UI: $seen")
        assertTrue(oldSearchCancelled, "la búsqueda antigua no se canceló")
    }

    @Test
    fun `given a search in progress when going back to the radar then it is cancelled and never shown`() = runTest {
        // Given
        var cancelled = false
        coEvery { searchFlight(any()) } coAnswers {
            try {
                delay(2_000)
            } catch (e: CancellationException) {
                cancelled = true
                throw e
            }
            Result.Success(listOf(aircraft(hex = "aaaaaa")))
        }
        val viewModel = viewModel()
        val seen = recordSearchHexes(viewModel)

        // When
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        advanceTimeBy(500)
        viewModel.onBackToRadar()
        advanceUntilIdle()

        // Then
        assertEquals(MainMode.RADAR, viewModel.uiState.value.mode)
        assertEquals(SearchState.Idle, viewModel.uiState.value.search)
        assertTrue(seen.none { it.isNotEmpty() })
        assertTrue(cancelled)
    }

    @Test
    fun `given an invalid text when searching then it shows the reason and does not query`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onQueryChange("IB-3412")
        viewModel.onSearch()
        advanceUntilIdle()

        // Then
        assertEquals(SearchState.Invalid(InvalidReason.INVALID_CHARACTERS), viewModel.uiState.value.search)
        coVerify(exactly = 0) { searchFlight(any()) }
    }

    @Test
    fun `given a flight that is not in the air when searching then the result is empty`() = runTest {
        // Given
        coEvery { searchFlight(any()) } returns Result.Success(emptyList())
        val viewModel = viewModel()

        // When
        viewModel.onQueryChange("ib 3412")
        viewModel.onSearch()
        advanceUntilIdle()

        // Then
        assertEquals(SearchState.Empty("IB3412"), viewModel.uiState.value.search)
    }

    @Test
    fun `given a failed search when retrying then it queries again and shows the result`() = runTest {
        // Given
        var calls = 0
        coEvery { searchFlight(any()) } coAnswers {
            calls++
            if (calls == 1) Result.Failure(DataError.NoConnection) else Result.Success(listOf(aircraft()))
        }
        val viewModel = viewModel()
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        advanceUntilIdle()
        val failed = viewModel.uiState.value.search

        // When
        viewModel.onRetrySearch()
        advanceUntilIdle()

        // Then
        assertEquals(SearchState.Error(DataError.NoConnection), failed)
        assertIs<SearchState.Success>(viewModel.uiState.value.search)
        coVerify(exactly = 2) { searchFlight(any()) }
    }

    @Test
    fun `given a slow radar refresh when searching then the radar is not cancelled`() = runTest {
        // Given
        coEvery { getNearbyAircraft() } coAnswers {
            delay(2_000)
            nearbyResult(nearby("aaaaaa"))
        }
        coEvery { searchFlight(any()) } returns Result.Success(listOf(aircraft(hex = "bbbbbb")))
        val viewModel = viewModel()

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceTimeBy(100)
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        advanceUntilIdle()

        // Then
        assertIs<SearchState.Success>(viewModel.uiState.value.search)
        assertEquals(listOf("aaaaaa"), (viewModel.uiState.value.radar as RadarState.Success).flights.map { it.hex })
    }

    @Test
    fun `given a slow radar when it keeps loading then the message changes at 3 and 6 seconds`() = runTest {
        // Given
        coEvery { getNearbyAircraft() } coAnswers {
            delay(10_000)
            nearbyResult(nearby("aaaaaa", 5.0))
        }
        val viewModel = viewModel()
        val stages = recordRadarStages(viewModel)

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceTimeBy(2_999)
        runCurrent()
        val beforeFirstHint = stages.last()
        advanceTimeBy(1)
        runCurrent()
        val firstHint = stages.last()
        advanceTimeBy(3_000)
        runCurrent()
        val secondHint = stages.last()
        advanceUntilIdle()

        // Then
        assertEquals(LoadingStage.INITIAL, beforeFirstHint)
        assertEquals(LoadingStage.LOCATING, firstHint)
        assertEquals(LoadingStage.RECEIVING, secondHint)
        assertIs<RadarState.Success>(viewModel.uiState.value.radar)
    }

    @Test
    fun `given a fast radar when it loads then no message is shown`() = runTest {
        // Given
        coEvery { getNearbyAircraft() } coAnswers {
            delay(2_000)
            nearbyResult(nearby("aaaaaa", 5.0))
        }
        val viewModel = viewModel()
        val stages = recordRadarStages(viewModel)

        // When
        viewModel.onPermissionChecked(granted = true)
        advanceUntilIdle()
        advanceTimeBy(10_000)

        // Then
        assertEquals(setOf(LoadingStage.INITIAL), stages.toSet())
        assertIs<RadarState.Success>(viewModel.uiState.value.radar)
    }

    @Test
    fun `given a slow search when it keeps loading then the message changes at 3 and 6 seconds`() = runTest {
        // Given
        coEvery { searchFlight(any()) } coAnswers {
            delay(10_000)
            Result.Success(listOf(aircraft(callsign = "IBE0654")))
        }
        val viewModel = viewModel()
        val stages = recordSearchStages(viewModel)

        // When
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        runCurrent()
        advanceTimeBy(3_000)
        runCurrent()
        val firstHint = stages.last()
        advanceTimeBy(3_000)
        runCurrent()
        val secondHint = stages.last()
        advanceUntilIdle()

        // Then
        assertEquals(LoadingStage.INITIAL, stages.first())
        assertEquals(LoadingStage.LOCATING, firstHint)
        assertEquals(LoadingStage.RECEIVING, secondHint)
        assertIs<SearchState.Success>(viewModel.uiState.value.search)
    }

    @Test
    fun `given a message on screen when a newer search starts then it starts again without message`() = runTest {
        // Given
        coEvery { searchFlight(any()) } coAnswers {
            delay(10_000)
            Result.Success(emptyList())
        }
        val viewModel = viewModel()
        viewModel.onQueryChange("IBE0654")
        viewModel.onSearch()
        runCurrent()
        advanceTimeBy(4_000)
        runCurrent()
        val beforeNewSearch = viewModel.uiState.value.search

        // When
        viewModel.onQueryChange("VLG1234")
        viewModel.onSearch()
        runCurrent()

        // Then
        assertEquals(SearchState.Loading(LoadingStage.LOCATING), beforeNewSearch)
        assertEquals(SearchState.Loading(LoadingStage.INITIAL), viewModel.uiState.value.search)
    }

    private val area = NearbyArea.around(GeoPoint(lat = 40.4719, lon = -3.5626))

    private fun nearbyResult(vararg flights: NearbyAircraft): Result<NearbyFlights, NearbyError> =
        Result.Success(NearbyFlights(area = area, flights = flights.toList()))

    private fun TestScope.recordRadarStages(viewModel: MainViewModel): List<LoadingStage> {
        val seen = mutableListOf<LoadingStage>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { state -> (state.radar as? RadarState.Loading)?.let { seen += it.stage } }
        }
        return seen
    }

    private fun TestScope.recordSearchStages(viewModel: MainViewModel): List<LoadingStage> {
        val seen = mutableListOf<LoadingStage>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { state -> (state.search as? SearchState.Loading)?.let { seen += it.stage } }
        }
        return seen
    }

    private fun TestScope.recordRadarHexes(viewModel: MainViewModel): List<List<String>> {
        val seen = mutableListOf<List<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { state ->
                seen += (state.radar as? RadarState.Success)?.flights?.map { it.hex }.orEmpty()
            }
        }
        return seen
    }

    private fun TestScope.recordSearchHexes(viewModel: MainViewModel): List<List<String>> {
        val seen = mutableListOf<List<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { state ->
                seen += (state.search as? SearchState.Success)?.flights?.map { it.hex }.orEmpty()
            }
        }
        return seen
    }
}
