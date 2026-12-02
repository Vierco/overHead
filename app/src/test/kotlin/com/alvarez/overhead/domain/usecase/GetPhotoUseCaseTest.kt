package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.repository.PhotoRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetPhotoUseCaseTest {
    private val repository = mockk<PhotoRepository>()
    private val useCase = GetPhotoUseCase(repository)

    @Test
    fun `given an icao hex when invoked then it delegates to the repository`() = runTest {
        // Given
        val photo = AircraftPhoto(
            imageUrl = "https://t.plnspttrs.net/19694/1974717_508d997f38_280.jpg",
            photographer = "Lukas Schmid",
            pageUrl = "https://www.planespotters.net/photo/1974717",
        )
        coEvery { repository.getPhoto("3450d8") } returns Result.Success(photo)

        // When
        val result = useCase("3450D8")

        // Then
        assertEquals(Result.Success(photo), result)
    }

    @Test
    fun `given a non icao hex when invoked then there is no photo and no request`() = runTest {
        // When
        val result = useCase("~2a1b3c")

        // Then
        assertEquals(Result.Success(null), result)
        coVerify(exactly = 0) { repository.getPhoto(any()) }
    }
}
