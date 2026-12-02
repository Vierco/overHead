package com.alvarez.overhead.domain.model

/** Foto de planespotters.net. [photographer] y [pageUrl] son obligatorios por la atribución (SPEC-0002 RF-4). */
data class AircraftPhoto(val imageUrl: String, val photographer: String, val pageUrl: String)
