package com.alvarez.overhead.data.remote

import com.alvarez.overhead.data.remote.dto.AircraftResponseDto
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * adsb.lol API v2 (ADR-0006). Funciones `suspend`: cancelar la corrutina cancela la petición HTTP
 * (ADR-0005).
 */
interface AdsbLolService {
    @GET("point/{lat}/{lon}/{radius}")
    suspend fun nearby(
        @Path("lat") lat: String,
        @Path("lon") lon: String,
        @Path("radius") radiusNm: Int,
    ): AircraftResponseDto

    @GET("callsign/{callsign}")
    suspend fun byCallsign(@Path("callsign") callsign: String): AircraftResponseDto

    @GET("hex/{hex}")
    suspend fun byHex(@Path("hex") hex: String): AircraftResponseDto
}
