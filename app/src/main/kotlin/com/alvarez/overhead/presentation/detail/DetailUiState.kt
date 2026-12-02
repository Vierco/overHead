package com.alvarez.overhead.presentation.detail

import androidx.compose.runtime.Immutable
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.Wind

/** Estado del detalle (SPEC-0002 §Estados de UI). La ruta y la foto se cargan cada una por su lado. */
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

    /** «Este avión ya no está emitiendo» (o el hex de la ruta no es válido). */
    data object NotFound : AircraftState

    data class Error(val error: DataError) : AircraftState
}

/** Sección opcional: ruta o foto. Sin dato, 404 o error se muestran igual (SPEC-0002 §Estados de UI). */
@Immutable
sealed interface SectionState<out T> {
    data object Loading : SectionState<Nothing>

    data class Available<T>(val value: T) : SectionState<T>

    data object Unavailable : SectionState<Nothing>
}

/** Valores en bruto del avión; el formato (unidades, idioma) lo pone la UI. */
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

/** Origen y destino ya resueltos a código corto (IATA, ICAO o nombre) y a nombre legible. */
@Immutable
data class RouteDetailUi(
    val originCode: String,
    val destinationCode: String,
    val originName: String?,
    val destinationName: String?,
)
