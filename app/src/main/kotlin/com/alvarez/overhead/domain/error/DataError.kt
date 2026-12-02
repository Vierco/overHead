package com.alvarez.overhead.domain.error

sealed interface DataError {
    data object NoConnection : DataError

    data object Timeout : DataError

    data object RateLimited : DataError

    data class Server(val code: Int) : DataError

    data object InvalidResponse : DataError
}
