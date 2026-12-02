package com.alvarez.overhead.domain.model

/** Ruta estimada a partir del indicativo: es colaborativa, no un plan de vuelo (SPEC-0002 RF-5). */
data class Route(val origin: Airport, val destination: Airport)

data class Airport(val icao: String?, val iata: String?, val name: String?, val city: String?)
