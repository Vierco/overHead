package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.aircraft
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.DetailError
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.repository.AircraftRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetAircraftUseCaseTest {
    private val repository = mockk<AircraftRepository>()
    private val useCase = GetAircraftUseCase(repository)

    @Test
    fun `given the repository has the aircraft when invoked then it returns the snapshot`() = runTest {
        // Given
        val snapshot = AircraftSnapshot(aircraft = aircraft(), distanceKm = 4.2)
        coEvery { repository.getAircraft("345691") } returns Result.Success(snapshot)

        // When
        val result = useCase("345691")

        // Then
        assertEquals(Result.Success(snapshot), result)
    }

    @Test
    fun `given an uppercase hex when invoked then the repository receives it in lowercase`() = runTest {
        // Given
        coEvery { repository.getAircraft("abcdef") } returns Result.Success(AircraftSnapshot(aircraft()))

        // When
        useCase("ABCDEF")

        // Then
        coVerify(exactly = 1) { repository.getAircraft("abcdef") }
    }

    @Test
    fun `given an invalid hex when invoked then it is not found and the repository is not called`() = runTest {
        // When
        val result = useCase("../abc")

        // Then
        assertEquals(Result.Failure(DetailError.NotFound), result)
        coVerify(exactly = 0) { repository.getAircraft(any()) }
    }

    @Test
    fun `given the aircraft is no longer emitting when invoked then it is not found`() = runTest {
        // Given
        coEvery { repository.getAircraft("345691") } returns Result.Success(null)

        // When
        val result = useCase("345691")

        // Then
        assertEquals(Result.Failure(DetailError.NotFound), result)
    }

    @Test
    fun `given the repository fails when invoked then the data error is propagated`() = runTest {
        // Given
        coEvery { repository.getAircraft("345691") } returns Result.Failure(DataError.Timeout)

        // When
        val result = useCase("345691")

        // Then
        assertEquals(Result.Failure(DetailError.Data(DataError.Timeout)), result)
    }
}
