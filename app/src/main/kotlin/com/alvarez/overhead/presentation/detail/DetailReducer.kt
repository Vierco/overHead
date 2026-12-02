package com.alvarez.overhead.presentation.detail

import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.model.AircraftSnapshot
import com.alvarez.overhead.domain.model.Airport
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.query.Callsigns

/** Lo que emite cada carga del detalle mientras avanza. */
internal sealed interface DetailUpdate {
    data object Started : DetailUpdate

    data class Loaded(val snapshot: AircraftSnapshot) : DetailUpdate

    data object NotFound : DetailUpdate

    data class Failed(val error: DataError) : DetailUpdate

    data class RouteResolved(val route: Route?) : DetailUpdate

    data class PhotoResolved(val photo: AircraftPhoto?) : DetailUpdate
}

internal fun DetailUiState.reduce(update: DetailUpdate): DetailUiState = when (update) {
    DetailUpdate.Started -> DetailUiState(title = title)

    is DetailUpdate.Loaded -> {
        val detail = update.snapshot.toDetail()
        copy(
            title = detail.callsign ?: detail.registration ?: detail.hex,
            aircraft = AircraftState.Loaded(detail),
        )
    }

    DetailUpdate.NotFound -> copy(aircraft = AircraftState.NotFound)

    is DetailUpdate.Failed -> copy(aircraft = AircraftState.Error(update.error))

    is DetailUpdate.RouteResolved -> copy(route = update.route?.toUi().toSection())

    is DetailUpdate.PhotoResolved -> copy(photo = update.photo.toSection())
}

private fun <T> T?.toSection(): SectionState<T> =
    if (this != null) SectionState.Available(this) else SectionState.Unavailable

private fun AircraftSnapshot.toDetail(): FlightDetailUi = with(aircraft) {
    FlightDetailUi(
        hex = hex,
        callsign = callsign,
        airlineCode = callsign?.let { Callsigns.airlineCode(it) },
        registration = registration,
        typeCode = typeCode,
        squawk = squawk,
        altitudeFeet = (altitude as? Altitude.Barometric)?.feet,
        onGround = altitude == Altitude.OnGround,
        verticalRateFpm = verticalRateFpm,
        phase = flightPhase,
        groundSpeedKt = groundSpeedKt,
        trueAirspeedKt = telemetry.trueAirspeedKt,
        mach = telemetry.mach,
        wind = telemetry.wind,
        // Rumbo magnético si el avión lo emite; si no, la derrota respecto al suelo (SPEC-0002 RF-6).
        headingDeg = telemetry.magneticHeadingDeg ?: trackDeg,
        isMagneticHeading = telemetry.magneticHeadingDeg != null,
        distanceKm = distanceKm,
    )
}

private fun Route.toUi(): RouteDetailUi = RouteDetailUi(
    originCode = origin.shortCode(),
    destinationCode = destination.shortCode(),
    originName = origin.city ?: origin.name,
    destinationName = destination.city ?: destination.name,
)

/** IATA si existe; si no, ICAO; si no, el nombre (SPEC-0002 §Casos borde). */
private fun Airport.shortCode(): String = iata ?: icao ?: name ?: "?"
