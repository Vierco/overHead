package com.alvarez.overhead.domain.usecase

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.query.AircraftHex
import com.alvarez.overhead.domain.repository.PhotoRepository
import javax.inject.Inject

class GetPhotoUseCase @Inject constructor(private val photoRepository: PhotoRepository) {
    suspend operator fun invoke(hex: String): Result<AircraftPhoto?, DataError> {
        if (!AircraftHex.isIcao(hex)) return Result.Success(null)
        return photoRepository.getPhoto(hex.lowercase())
    }
}
