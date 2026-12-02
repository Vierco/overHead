package com.alvarez.overhead.presentation.detail

import androidx.compose.runtime.Immutable
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.Wind

@Immutable
data class DetailUiState(
    val title: String? = null,
    val aircraft: AircraftState = AircraftState.Loading,
    val route: SectionState<RouteDetailUi> = SectionState.Loading,
    val photo: SectionState<AircraftPhoto> = SectionState.Loading,
)

@Immutable
sealed interface AircraftState {
    data object Loading : AircraftState

    data class Loaded(val detail: FlightDetailUi) : AircraftState

    data object NotFound : AircraftState

    data class Error(val error: DataError) : AircraftState
}

@Immutable
sealed interface SectionState<out T> {
    data object Loading : SectionState<Nothing>

    data class Available<T>(val value: T) : SectionState<T>

    data object Unavailable : SectionState<Nothing>
}

@Immutable
data class FlightDetailUi(
    val hex: String,
    val callsign: String?,
    val airlineCode: String?,
    val registration: String?,
    val typeCode: String?,
    val squawk: String?,
    val altitudeFeet: Int?,
    val onGround: Boolean,
    val verticalRateFpm: Int?,
    val phase: FlightPhase,
    val groundSpeedKt: Double?,
    val trueAirspeedKt: Int?,
    val mach: Double?,
    val wind: Wind?,
    val headingDeg: Double?,
    val isMagneticHeading: Boolean,
    val distanceKm: Double?,
)

@Immutable
data class RouteDetailUi(
    val originCode: String,
    val destinationCode: String,
    val originName: String?,
    val destinationName: String?,
)
