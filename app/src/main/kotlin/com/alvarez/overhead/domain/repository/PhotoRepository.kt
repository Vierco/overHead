package com.alvarez.overhead.domain.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto

/** Port de las fotos (planespotters.net). */
interface PhotoRepository {
    /** Primera foto del avión, o `null` si no tiene ninguna. */
    suspend fun getPhoto(hex: String): Result<AircraftPhoto?, DataError>
}
