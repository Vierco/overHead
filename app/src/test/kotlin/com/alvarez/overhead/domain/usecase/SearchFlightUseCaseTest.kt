package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.aircraft
import com.alvarez.overhead.domain.callsignQuery
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.repository.AircraftRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchFlightUseCaseTest {
    private val repository = mockk<AircraftRepository>()
    private val useCase = SearchFlightUseCase(repository)

    private val typed = callsignQuery("IBE654")
    private val padded = callsignQuery("IBE0654")

    @Test
    fun `given an exact match when searching then it returns it without retrying`() = runTest {
        // Given
        coEvery { repository.byCallsign(typed) } returns Result.Success(listOf(aircraft(callsign = "IBE654")))

        // When
        val result = useCase(typed)

        // Then
        assertEquals(listOf("IBE654"), result.callsigns())
        coVerify(exactly = 1) { repository.byCallsign(any()) }
    }

    @Test
    fun `given no exact match and a short number when searching then it retries once with zeros`() = runTest {
        // Given
        coEvery { repository.byCallsign(typed) } returns Result.Success(emptyList())
        coEvery { repository.byCallsign(padded) } returns Result.Success(listOf(aircraft(callsign = "IBE0654")))

        // When
        val result = useCase(typed)

        // Then
        assertEquals(listOf("IBE0654"), result.callsigns())
        coVerify(exactly = 1) { repository.byCallsign(typed) }
        coVerify(exactly = 1) { repository.byCallsign(padded) }
    }

    @Test
    fun `given no match and nothing to pad when searching then it does not retry`() = runTest {
        // Given
        coEvery { repository.byCallsign(padded) } returns Result.Success(emptyList())

        // When
        val result = useCase(padded)

        // Then
        assertEquals(Result.Success(emptyList()), result)
        coVerify(exactly = 1) { repository.byCallsign(any()) }
    }

    @Test
    fun `given the exact search fails when searching then the error is returned without retrying`() = runTest {
        // Given
        coEvery { repository.byCallsign(typed) } returns Result.Failure(DataError.NoConnection)

        // When
        val result = useCase(typed)

        // Then
        assertEquals(Result.Failure(DataError.NoConnection), result)
        coVerify(exactly = 0) { repository.byCallsign(padded) }
    }

    @Test
    fun `given a match that is on ground when searching then it is filtered out and not retried`() = runTest {
        // Given
        val onGround = aircraft(callsign = "IBE654", altitude = Altitude.OnGround)
        coEvery { repository.byCallsign(typed) } returns Result.Success(listOf(onGround))

        // When
        val result = useCase(typed)

        // Then
        assertEquals(Result.Success(emptyList()), result)
        coVerify(exactly = 0) { repository.byCallsign(padded) }
    }

    @Test
    fun `given several matches when searching then they are unique and sorted by callsign then hex`() = runTest {
        // Given
        val query = callsignQuery("UAL1372")
        coEvery { repository.byCallsign(query) } returns Result.Success(
            listOf(
                aircraft(hex = "cccccc", callsign = null),
                aircraft(hex = "bbbbbb", callsign = "UAL1372"),
                aircraft(hex = "aaaaaa", callsign = "UAL1372"),
                aircraft(hex = "bbbbbb", callsign = "UAL1372"),
            ),
        )

        // When
        val result = useCase(query)

        // Then
        assertEquals(listOf("aaaaaa", "bbbbbb", "cccccc"), (result as Result.Success).value.map { it.hex })
    }

    private fun Result<List<Aircraft>, DataError>.callsigns(): List<String?> =
        (this as Result.Success).value.map { it.callsign }
}
