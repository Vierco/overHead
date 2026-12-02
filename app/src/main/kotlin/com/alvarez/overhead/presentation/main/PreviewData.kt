package com.alvarez.overhead.presentation.main

import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.GeoPoint
import java.time.LocalTime

/** Datos de ejemplo para las `@Preview`, basados en vuelos reales de las fixtures. */
internal object PreviewData {
    val radarFlights = listOf(
        FlightCardUi(
            hex = "348383",
            callsign = "IBB8AQ",
            airlineCode = "IBB",
            registration = "EC-ONG",
            typeCode = "E295",
            altitudeFeet = 1600,
            groundSpeedKt = 166,
            verticalRateFpm = 768,
            phase = FlightPhase.CLIMB,
            trackDeg = 359.3,
            distanceKm = 4.6,
            bearingDeg = 347.3,
            route = RouteUi.Known(origin = "MAD", destination = "VGO"),
            isHeader = true,
        ),
        FlightCardUi(
            hex = "34324f",
            callsign = "IBE1400",
            airlineCode = "IBE",
            registration = "EC-LEI",
            typeCode = "A319",
            altitudeFeet = 2500,
            groundSpeedKt = 139,
            verticalRateFpm = -960,
            phase = FlightPhase.DESCENT,
            trackDeg = 322.3,
            distanceKm = 6.4,
            bearingDeg = 142.4,
            route = RouteUi.Loading,
            isHeader = false,
        ),
        FlightCardUi(
            hex = "39de50",
            callsign = "TVF81GL",
            airlineCode = "TVF",
            registration = "F-HXSQ",
            typeCode = "A20N",
            altitudeFeet = 38000,
            groundSpeedKt = 403,
            verticalRateFpm = 0,
            phase = FlightPhase.LEVEL,
            trackDeg = 8.9,
            distanceKm = 20.1,
            bearingDeg = 107.9,
            route = RouteUi.Unknown,
            isHeader = false,
        ),
    )

    val searchFlight = radarFlights[1].copy(distanceKm = null, bearingDeg = null, route = RouteUi.Unknown)

    val radarSuccess = MainUiState(
        radar = RadarState.Success(
            flights = radarFlights,
            center = GeoPoint(lat = 40.47, lon = -3.56),
            isRefreshing = false,
            updatedAt = LocalTime.of(16, 32),
        ),
    )
}
