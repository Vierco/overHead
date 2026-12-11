package com.alvarez.overhead.presentation.main

import androidx.compose.runtime.Immutable
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.query.InvalidReason
import java.time.LocalTime

@Immutable
data class MainUiState(
    val query: String = "",
    val mode: MainMode = MainMode.RADAR,
    val radar: RadarState = RadarState.Loading(),
    val search: SearchState = SearchState.Idle,
)

enum class MainMode { RADAR, SEARCH }

enum class LocationPermission { UNKNOWN, GRANTED, REQUIRED, PERMANENTLY_DENIED }

enum class LoadingStage { INITIAL, LOCATING, RECEIVING }

@Immutable
sealed interface RadarState {
    data object PermissionRequired : RadarState

    data object PermissionDenied : RadarState

    data class Loading(val stage: LoadingStage = LoadingStage.INITIAL) : RadarState

    data class Empty(val center: GeoPoint) : RadarState

    data class Error(val error: NearbyError) : RadarState

    data class Success(
        val flights: List<FlightCardUi>,
        val center: GeoPoint,
        val isRefreshing: Boolean,
        val updatedAt: LocalTime,
    ) : RadarState
}

@Immutable
sealed interface SearchState {
    data object Idle : SearchState

    data class Invalid(val reason: InvalidReason) : SearchState

    data class Loading(val stage: LoadingStage = LoadingStage.INITIAL) : SearchState

    data class Empty(val callsign: String) : SearchState

    data class Error(val error: DataError) : SearchState

    data class Success(val flights: List<FlightCardUi>) : SearchState
}

@Immutable
data class FlightCardUi(
    val hex: String,
    val callsign: String?,
    val airlineCode: String?,
    val registration: String?,
    val typeCode: String?,
    val altitudeFeet: Int?,
    val groundSpeedKt: Int?,
    val verticalRateFpm: Int?,
    val phase: FlightPhase,
    val trackDeg: Double?,
    val distanceKm: Double?,
    val bearingDeg: Double?,
    val route: RouteUi,
    val isHeader: Boolean,
)

@Immutable
sealed interface RouteUi {
    data object Loading : RouteUi

    data class Known(val origin: String, val destination: String) : RouteUi

    data object Unknown : RouteUi
}
