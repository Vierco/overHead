package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.domain.repository.OnboardingRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IsWelcomeSeenUseCaseTest {
    private val repository = mockk<OnboardingRepository>()
    private val useCase = IsWelcomeSeenUseCase(repository)

    @Test
    fun `given the welcome was seen when asked then it returns true`() = runTest {
        // Given
        coEvery { repository.isWelcomeSeen() } returns true

        // Then
        assertTrue(useCase())
    }

    @Test
    fun `given the welcome was never seen when asked then it returns false`() = runTest {
        // Given
        coEvery { repository.isWelcomeSeen() } returns false

        // Then
        assertFalse(useCase())
    }
}
