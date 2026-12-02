package com.alvarez.overhead.domain.repository

/** Port del único dato persistido: si ya se vio la bienvenida (SPEC-0003). Domain no conoce DataStore. */
interface OnboardingRepository {
    /** `false` si nunca se pulsó «Comenzar» o si no se puede leer (SPEC-0003 RN-3). */
    suspend fun isWelcomeSeen(): Boolean

    suspend fun markWelcomeSeen()
}
