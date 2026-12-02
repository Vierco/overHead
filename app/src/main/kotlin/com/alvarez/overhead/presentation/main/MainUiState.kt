package com.alvarez.overhead.presentation.main

import androidx.compose.runtime.Immutable
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.query.InvalidReason
import java.time.LocalTime

/** Estado completo de la pantalla principal (SPEC-0001 §Estados de UI). */
@Immutable
data class MainUiState(
    val query: String = "",
    val mode: MainMode = MainMode.RADAR,
    val radar: RadarState = RadarState.Loading,
    val search: SearchState = SearchState.Idle,
)

/** RADAR con la caja vacía; SEARCH en cuanto hay texto (el radar se pliega). */
enum class MainMode { RADAR, SEARCH }

/** Estado del permiso de ubicación, que comprueba la UI (es de Android) y comunica al ViewModel. */
enum class LocationPermission { UNKNOWN, GRANTED, REQUIRED, PERMANENTLY_DENIED }

@Immutable
sealed interface RadarState {
    data object PermissionRequired : RadarState

    data object PermissionDenied : RadarState

    /** Localizando y consultando la zona (una sola llamada al use case). */
    data object Loading : RadarState

    /** Ningún avión en vuelo en la zona; [center] es su centro redondeado. */
    data class Empty(val center: GeoPoint) : RadarState

    data class Error(val error: NearbyError) : RadarState

    /** [center] es el centro redondeado de la zona consultada, el que se envía a la API (SPEC-0001 RN-1). */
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

    /** Texto no válido: ayuda bajo la caja y ninguna petición (RN-11). */
    data class Invalid(val reason: InvalidReason) : SearchState

    data object Loading : SearchState

    data class Empty(val callsign: String) : SearchState

    data class Error(val error: DataError) : SearchState

    data class Success(val flights: List<FlightCardUi>) : SearchState
}

/** Lo que pinta una tarjeta. Valores en bruto: el formato (unidades, idioma) lo pone la UI. */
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
