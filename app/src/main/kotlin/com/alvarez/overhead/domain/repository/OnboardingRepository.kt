package com.alvarez.overhead.domain.repository

interface OnboardingRepository {
    suspend fun isWelcomeSeen(): Boolean

    suspend fun markWelcomeSeen()
}
