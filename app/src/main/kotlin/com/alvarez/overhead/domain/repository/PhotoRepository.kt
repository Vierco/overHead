package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto

interface PhotoRepository {
    suspend fun getPhoto(hex: String): Result<AircraftPhoto?, DataError>
}
