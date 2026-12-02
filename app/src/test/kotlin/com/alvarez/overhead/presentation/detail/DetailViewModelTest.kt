package com.alvarez.overhead.presentation.detail

import androidx.lifecycle.SavedStateHandle
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.aircraft
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.DetailError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.model.Airport
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.usecase.GetAircraftUseCase
import com.alvarez.overhead.domain.usecase.GetPhotoUseCase
import com.alvarez.overhead.domain.usecase.GetRouteUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val getAircraft = mockk<GetAircraftUseCase>()
    private val getRoute = mockk<GetRouteUseCase>()
    private val getPhoto = mockk<GetPhotoUseCase>()

    private val snapshot = AircraftSnapshot(aircraft = aircraft(hex = "348383", callsign = "IBB8AQ"), distanceKm = 4.6)
    private val route = Route(
        origin = Airport(icao = "LEMD", iata = "MAD", name = "Madrid Barajas", city = "Madrid"),
        destination = Airport(icao = "LEBB", iata = "BIO", name = "Bilbao", city = "Bilbao"),
    )
    private val photo = AircraftPhoto(
        imageUrl = "https://t.plnspttrs.net/19694/1974717_508d997f38_280.jpg",
        photographer = "Lukas Schmid",
        pageUrl = "https://www.planespotters.net/photo/1974717",
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { getAircraft("348383") } returns Result.Success(snapshot)
        coEvery { getRoute(any()) } returns Result.Success(route)
        coEvery { getPhoto(any()) } returns Result.Success(photo)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(hex: String? = "348383") = DetailViewModel(
        savedStateHandle = SavedStateHandle(listOfNotNull(hex?.let { DetailViewModel.HEX_ARG to it }).toMap()),
        getAircraft = getAircraft,
        getRoute = getRoute,
        getPhoto = getPhoto,
    )

    @Test
    fun `given the hex in the saved state when opened then it shows aircraft route and photo`() = runTest {
        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("IBB8AQ", state.title)
        val detail = assertIs<AircraftState.Loaded>(state.aircraft).detail
        assertEquals("IBB", detail.airlineCode)
        assertEquals(4.6, detail.distanceKm)
        assertEquals(
            SectionState.Available(RouteDetailUi("MAD", "BIO", originName = "Madrid", destinationName = "Bilbao")),
            state.route,
        )
        assertEquals(SectionState.Available(photo), state.photo)
        coVerify(exactly = 1) { getAircraft("348383") }
        coVerify(exactly = 1) { getRoute("IBB8AQ") }
        coVerify(exactly = 1) { getPhoto("348383") }
    }

    @Test
    fun `given route and photo with different delays when opened then both load in parallel`() = runTest {
        // Given: en serie tardarían 500 ms; en paralelo, lo que tarde la más lenta (300 ms)
        coEvery { getRoute(any()) } coAnswers {
            delay(300)
            Result.Success(route)
        }
        coEvery { getPhoto(any()) } coAnswers {
            delay(200)
            Result.Success(photo)
        }
        val viewModel = viewModel()

        // When
        advanceTimeBy(301)
        runCurrent()

        // Then
        assertIs<SectionState.Available<*>>(viewModel.uiState.value.route)
        assertIs<SectionState.Available<*>>(viewModel.uiState.value.photo)
    }

    @Test
    fun `given the route fails when opened then the photo and the aircraft are still shown`() = runTest {
        // Given
        coEvery { getRoute(any()) } returns Result.Failure(DataError.Server(503))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertEquals(SectionState.Unavailable, viewModel.uiState.value.route)
        assertEquals(SectionState.Available(photo), viewModel.uiState.value.photo)
        assertIs<AircraftState.Loaded>(viewModel.uiState.value.aircraft)
    }

    @Test
    fun `given an aircraft without callsign when opened then there is no route and it is not requested`() = runTest {
        // Given
        coEvery { getAircraft("348383") } returns Result.Success(AircraftSnapshot(aircraft(callsign = null)))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertEquals(SectionState.Unavailable, viewModel.uiState.value.route)
        coVerify(exactly = 0) { getRoute(any()) }
    }

    @Test
    fun `given the aircraft no longer emits when opened then it is not found and nothing else is requested`() =
        runTest {
            // Given
            coEvery { getAircraft("348383") } returns Result.Failure(DetailError.NotFound)

            // When
            val viewModel = viewModel()
            advanceUntilIdle()

            // Then
            assertEquals(AircraftState.NotFound, viewModel.uiState.value.aircraft)
            coVerify(exactly = 0) { getRoute(any()) }
            coVerify(exactly = 0) { getPhoto(any()) }
        }

    @Test
    fun `given no hex in the saved state when opened then it is not found`() = runTest {
        // Given
        coEvery { getAircraft("") } returns Result.Failure(DetailError.NotFound)

        // When
        val viewModel = viewModel(hex = null)
        advanceUntilIdle()

        // Then
        assertEquals(AircraftState.NotFound, viewModel.uiState.value.aircraft)
    }

    @Test
    fun `given a network error when retrying then it loads the aircraft`() = runTest {
        // Given
        var calls = 0
        coEvery { getAircraft("348383") } coAnswers {
            calls++
            if (calls == 1) Result.Failure(DetailError.Data(DataError.NoConnection)) else Result.Success(snapshot)
        }
        val viewModel = viewModel()
        advanceUntilIdle()
        val failed = viewModel.uiState.value.aircraft

        // When
        viewModel.onRetry()
        advanceUntilIdle()

        // Then
        assertEquals(AircraftState.Error(DataError.NoConnection), failed)
        assertIs<AircraftState.Loaded>(viewModel.uiState.value.aircraft)
        coVerify(exactly = 2) { getAircraft("348383") }
    }

    @Test
    fun `given a slow photo when reloading then the old request is cancelled`() = runTest {
        // Given
        var photoCancelled = false
        coEvery { getPhoto(any()) } coAnswers {
            try {
                delay(2_000)
            } catch (e: CancellationException) {
                photoCancelled = true
                throw e
            }
            Result.Success(photo)
        }
        val viewModel = viewModel()
        advanceTimeBy(500)

        // When
        viewModel.onRetry()
        runCurrent()

        // Then
        assertTrue(photoCancelled, "la petición de la foto anterior no se canceló")
    }
}
