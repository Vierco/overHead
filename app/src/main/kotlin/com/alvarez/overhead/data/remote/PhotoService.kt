package com.alvarez.overhead.data.remote

import com.alvarez.overhead.data.remote.dto.PhotosResponseDto
import retrofit2.http.GET
import retrofit2.http.Path

/** planespotters.net. Exige un User-Agent con contacto: lo añade [UserAgentInterceptor]. */
interface PhotoService {
    @GET("photos/hex/{hex}")
    suspend fun photosByHex(@Path("hex") hex: String): PhotosResponseDto
}
