package com.alvarez.overhead.domain.error

sealed interface LocationError {
    data object PermissionMissing : LocationError

    data object Disabled : LocationError

    data object Unavailable : LocationError
}
