package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.domain.repository.OnboardingRepository
import javax.inject.Inject

class MarkWelcomeSeenUseCase @Inject constructor(private val repository: OnboardingRepository) {
    suspend operator fun invoke() = repository.markWelcomeSeen()
}
