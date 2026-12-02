package com.alvarez.overhead.domain.error

sealed interface DetailError {
    data object NotFound : DetailError

    data class Data(val error: DataError) : DetailError
}
