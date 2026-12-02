package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.domain.repository.OnboardingRepository
import javax.inject.Inject

/** Guarda que se pulsó «Comenzar»: la bienvenida no vuelve a salir (SPEC-0003 RN-1). */
class MarkWelcomeSeenUseCase @Inject constructor(private val repository: OnboardingRepository) {
    suspend operator fun invoke() = repository.markWelcomeSeen()
}
