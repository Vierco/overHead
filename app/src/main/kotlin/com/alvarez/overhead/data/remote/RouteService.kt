package com.alvarez.overhead.data.remote

import com.alvarez.overhead.data.remote.dto.RouteDto
import retrofit2.http.GET
import retrofit2.http.Path

/** vrs-standing-data.adsb.lol (CC0). Una ruta inexistente devuelve un `404` con cuerpo HTML. */
interface RouteService {
    @GET("routes/{prefix}/{callsign}.json")
    suspend fun route(@Path("prefix") prefix: String, @Path("callsign") callsign: String): RouteDto
}
