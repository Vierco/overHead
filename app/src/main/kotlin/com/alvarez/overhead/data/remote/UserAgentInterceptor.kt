package com.alvarez.overhead.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Añade el User-Agent que exige planespotters.net (sin él responde `403`). Solo se instala en su cliente
 * (RULES.md §Networking). El contacto es la URL pública del repositorio, nunca un correo personal.
 */
class UserAgentInterceptor(private val userAgent: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(
        chain.request().newBuilder()
            .header(HEADER, userAgent)
            .build(),
    )

    private companion object {
        const val HEADER = "User-Agent"
    }
}
