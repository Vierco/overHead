package com.alvarez.overhead.domain.model

data class Route(val origin: Airport, val destination: Airport)

data class Airport(val icao: String?, val iata: String?, val name: String?, val city: String?)
