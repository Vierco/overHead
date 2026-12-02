package com.alvarez.overhead.data.repository

import com.alvarez.overhead.core.DispatcherProvider
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.map
import com.alvarez.overhead.data.mapper.toAircraftPhoto
import com.alvarez.overhead.data.remote.PhotoService
import com.alvarez.overhead.data.remote.safeApiCall
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.repository.PhotoRepository
import javax.inject.Inject

class PhotoRepositoryImpl @Inject constructor(
    private val service: PhotoService,
    private val dispatchers: DispatcherProvider,
) : PhotoRepository {
    override suspend fun getPhoto(hex: String): Result<AircraftPhoto?, DataError> =
        safeApiCall(dispatchers.io) { service.photosByHex(hex) }.map { it.toAircraftPhoto() }
}
