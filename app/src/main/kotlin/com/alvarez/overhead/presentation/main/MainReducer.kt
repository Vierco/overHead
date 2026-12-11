package com.alvarez.overhead.presentation.main

import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.Airport
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.NearbyFlights
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.query.Callsigns
import com.alvarez.overhead.domain.query.InvalidReason
import java.time.LocalTime
import kotlin.math.roundToInt

internal sealed interface RadarUpdate {
    data object Started : RadarUpdate

    data class Slow(val stage: LoadingStage) : RadarUpdate

    data class Loaded(val result: NearbyFlights, val at: LocalTime) : RadarUpdate

    data class Failed(val error: NearbyError) : RadarUpdate

    data class RouteResolved(val callsign: String, val route: Route?) : RadarUpdate
}

internal sealed interface SearchUpdate {
    data object Cleared : SearchUpdate

    data class Invalid(val reason: InvalidReason) : SearchUpdate

    data object Started : SearchUpdate

    data class Slow(val stage: LoadingStage) : SearchUpdate

    data class Loaded(val callsign: String, val flights: List<Aircraft>) : SearchUpdate

    data class Failed(val error: DataError) : SearchUpdate

    data class RouteResolved(val callsign: String, val route: Route?) : SearchUpdate
}

internal fun RadarState.reduce(update: RadarUpdate): RadarState = when (update) {
    RadarUpdate.Started -> if (this is RadarState.Success) copy(isRefreshing = true) else RadarState.Loading()

    is RadarUpdate.Slow -> if (this is RadarState.Loading) copy(stage = update.stage) else this

    is RadarUpdate.Loaded -> if (update.result.flights.isEmpty()) {
        RadarState.Empty(center = update.result.area.center)
    } else {
        RadarState.Success(
            flights = update.result.flights.mapIndexed { index, flight -> flight.toCard(isHeader = index == 0) },
            center = update.result.area.center,
            isRefreshing = false,
            updatedAt = update.at,
        )
    }

    is RadarUpdate.Failed -> RadarState.Error(update.error)

    is RadarUpdate.RouteResolved -> if (this is RadarState.Success) {
        copy(flights = flights.withRoute(update.callsign, update.route))
    } else {
        this
    }
}

internal fun SearchState.reduce(update: SearchUpdate): SearchState = when (update) {
    SearchUpdate.Cleared -> SearchState.Idle

    is SearchUpdate.Invalid -> SearchState.Invalid(update.reason)

    SearchUpdate.Started -> SearchState.Loading()

    is SearchUpdate.Slow -> if (this is SearchState.Loading) copy(stage = update.stage) else this

    is SearchUpdate.Loaded -> if (update.flights.isEmpty()) {
        SearchState.Empty(update.callsign)
    } else {
        SearchState.Success(update.flights.map { it.toCard(distanceKm = null, bearingDeg = null, isHeader = false) })
    }

    is SearchUpdate.Failed -> SearchState.Error(update.error)

    is SearchUpdate.RouteResolved -> if (this is SearchState.Success) {
        copy(flights = flights.withRoute(update.callsign, update.route))
    } else {
        this
    }
}

private fun NearbyAircraft.toCard(isHeader: Boolean): FlightCardUi =
    aircraft.toCard(distanceKm = distanceKm, bearingDeg = bearingDeg, isHeader = isHeader)

private fun Aircraft.toCard(distanceKm: Double?, bearingDeg: Double?, isHeader: Boolean): FlightCardUi = FlightCardUi(
    hex = hex,
    callsign = callsign,
    airlineCode = callsign?.let { Callsigns.airlineCode(it) },
    registration = registration,
    typeCode = typeCode,
    altitudeFeet = (altitude as? Altitude.Barometric)?.feet,
    groundSpeedKt = groundSpeedKt?.roundToInt(),
    verticalRateFpm = verticalRateFpm,
    phase = flightPhase,
    trackDeg = trackDeg,
    distanceKm = distanceKm,
    bearingDeg = bearingDeg,
    route = if (callsign != null) RouteUi.Loading else RouteUi.Unknown,
    isHeader = isHeader,
)

private fun List<FlightCardUi>.withRoute(callsign: String, route: Route?): List<FlightCardUi> {
    val routeUi = route?.let { RouteUi.Known(it.origin.shortCode(), it.destination.shortCode()) } ?: RouteUi.Unknown
    return map { card -> if (card.callsign == callsign) card.copy(route = routeUi) else card }
}

private fun Airport.shortCode(): String = iata ?: icao ?: name ?: "?"
