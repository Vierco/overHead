package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.domain.repository.OnboardingRepository
import javax.inject.Inject

/** ¿Hay que mostrar la bienvenida al arrancar? (SPEC-0003 RF-1 y RF-4). */
class IsWelcomeSeenUseCase @Inject constructor(private val repository: OnboardingRepository) {
    suspend operator fun invoke(): Boolean = repository.isWelcomeSeen()
}
