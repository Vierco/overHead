package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Airport
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.repository.RouteRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetRouteUseCaseTest {
    private val repository = mockk<RouteRepository>()
    private val useCase = GetRouteUseCase(repository)

    private val route = Route(
        origin = Airport(icao = "LEMD", iata = "MAD", name = "Madrid Barajas", city = "Madrid"),
        destination = Airport(icao = "LEBB", iata = "BIO", name = "Bilbao", city = "Bilbao"),
    )

    @Test
    fun `given a callsign with leading zeros when invoked then the repository receives the route format`() = runTest {
        // Given
        coEvery { repository.getRoute("IBE621") } returns Result.Success(route)

        // When
        val result = useCase("IBE0621 ")

        // Then
        assertEquals(Result.Success(route), result)
        coVerify(exactly = 1) { repository.getRoute("IBE621") }
    }

    @Test
    fun `given a callsign unsafe for the url when invoked then there is no route and no request`() = runTest {
        // When
        val result = useCase("IB/3412")

        // Then
        assertEquals(Result.Success(null), result)
        coVerify(exactly = 0) { repository.getRoute(any()) }
    }

    @Test
    fun `given the repository fails when invoked then the error is propagated`() = runTest {
        // Given
        coEvery { repository.getRoute("IBE621") } returns Result.Failure(DataError.Server(503))

        // When
        val result = useCase("IBE0621")

        // Then
        assertEquals(Result.Failure(DataError.Server(503)), result)
    }
}
