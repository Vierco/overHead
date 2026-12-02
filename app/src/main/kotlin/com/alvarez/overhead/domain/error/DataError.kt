package com.alvarez.overhead.domain.error

/** Fallos de una fuente de datos remota, ya traducidos desde las excepciones de red (RULES.md §Errores). */
sealed interface DataError {
    data object NoConnection : DataError

    data object Timeout : DataError

    data object RateLimited : DataError

    data class Server(val code: Int) : DataError

    data object InvalidResponse : DataError
}
