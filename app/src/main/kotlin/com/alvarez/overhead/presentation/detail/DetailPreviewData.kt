package com.alvarez.overhead.presentation.detail

import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.Wind

/** Datos de ejemplo para las `@Preview`, basados en la fixture real `hex_348383.json`. */
internal object DetailPreviewData {
    val loaded = DetailUiState(
        title = "IBB8AQ",
        aircraft = AircraftState.Loaded(
            FlightDetailUi(
                hex = "348383",
                callsign = "IBB8AQ",
                airlineCode = "IBB",
                registration = "EC-ONG",
                typeCode = "E295",
                squawk = "2651",
                altitudeFeet = 9250,
                onGround = false,
                verticalRateFpm = 2560,
                phase = FlightPhase.CLIMB,
                groundSpeedKt = 242.2,
                trueAirspeedKt = 244,
                mach = 0.376,
                wind = Wind(directionDeg = 355, speedKt = 12),
                headingDeg = 274.57,
                isMagneticHeading = true,
                distanceKm = 4.6,
            ),
        ),
        route = SectionState.Available(
            RouteDetailUi(originCode = "MAD", destinationCode = "VGO", originName = "Madrid", destinationName = "Vigo"),
        ),
        photo = SectionState.Unavailable,
    )
}
