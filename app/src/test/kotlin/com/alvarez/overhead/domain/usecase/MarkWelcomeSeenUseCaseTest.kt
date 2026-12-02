package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.domain.repository.OnboardingRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class MarkWelcomeSeenUseCaseTest {
    private val repository = mockk<OnboardingRepository>()
    private val useCase = MarkWelcomeSeenUseCase(repository)

    @Test
    fun `given the user starts when invoked then the welcome is stored as seen`() = runTest {
        // Given
        coEvery { repository.markWelcomeSeen() } just runs

        // When
        useCase()

        // Then
        coVerify(exactly = 1) { repository.markWelcomeSeen() }
    }
}
