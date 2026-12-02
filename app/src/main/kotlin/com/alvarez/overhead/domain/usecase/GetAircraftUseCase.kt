package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DetailError
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.query.AircraftHex
import com.alvarez.overhead.domain.repository.AircraftRepository
import javax.inject.Inject

/**
 * Avión del detalle a partir del hex que llega por navegación (SPEC-0002 RF-2).
 *
 * Un hex inválido no llega al repositorio (RN-1): se trata como «no encontrado».
 */
class GetAircraftUseCase @Inject constructor(private val aircraftRepository: AircraftRepository) {
    suspend operator fun invoke(hex: String): Result<AircraftSnapshot, DetailError> {
        if (!AircraftHex.isValid(hex)) return Result.Failure(DetailError.NotFound)
        return when (val result = aircraftRepository.getAircraft(hex.lowercase())) {
            is Result.Success -> result.value?.let { Result.Success(it) } ?: Result.Failure(DetailError.NotFound)
            is Result.Failure -> Result.Failure(DetailError.Data(result.error))
        }
    }
}
