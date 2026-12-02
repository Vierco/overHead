package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.domain.repository.OnboardingRepository
import javax.inject.Inject

class IsWelcomeSeenUseCase @Inject constructor(private val repository: OnboardingRepository) {
    suspend operator fun invoke(): Boolean = repository.isWelcomeSeen()
}
