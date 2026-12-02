package com.alvarez.overhead.presentation.components

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.alvarez.overhead.R
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.error.LocationError
import com.alvarez.overhead.domain.error.NearbyError
import com.alvarez.overhead.domain.model.CardinalDirection
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.flightLevel
import com.alvarez.overhead.domain.query.InvalidReason
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import java.text.NumberFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Formato de los valores para mostrar. Los textos de la app están en español (RULES.md §UI).

private val spanish: Locale = Locale.forLanguageTag("es-ES")
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private const val FULL_CIRCLE_DEG = 360

/** 34000 → «34.000». */
fun formatThousands(value: Int): String = NumberFormat.getIntegerInstance(spanish).format(value)

/** 4.643 → «4,6». */
fun formatOneDecimal(value: Double): String = String.format(spanish, "%.1f", value)

/** 0.776 → «0,78» (número de Mach). */
fun formatTwoDecimals(value: Double): String = String.format(spanish, "%.2f", value)

fun formatTime(time: LocalTime): String = time.format(timeFormatter)

/**
 * Coordenadas con punto decimal («42.81, -1.68»): con coma decimal se confundirían con el separador.
 * Ya vienen redondeadas a 2 decimales por la zona (SPEC-0001 RN-1).
 */
fun formatCoordinates(point: GeoPoint): String = String.format(Locale.ROOT, "%.2f, %.2f", point.lat, point.lon)

/** 42.3 → «042». */
fun formatHeading(degrees: Double): String = "%03d".format(spanish, degrees.roundToInt().mod(FULL_CIRCLE_DEG))

fun formatFlightLevel(feet: Int): String = "%03d".format(spanish, flightLevel(feet))

@Composable
@ReadOnlyComposable
fun altitudeText(feet: Int?): String =
    feet?.let { stringResource(R.string.unit_feet, formatThousands(it)) } ?: stringResource(R.string.value_unknown)

@Composable
@ReadOnlyComposable
fun speedText(knots: Int?): String =
    knots?.let { stringResource(R.string.unit_knots, formatThousands(it)) } ?: stringResource(R.string.value_unknown)

@Composable
@ReadOnlyComposable
fun distanceText(km: Double): String = stringResource(R.string.unit_km, formatOneDecimal(km))

/** «↑ +1.200 fpm», «→ Crucero», «↓ −800 fpm». Siempre con flecha y texto, nunca solo color. */
@Composable
@ReadOnlyComposable
fun phaseText(phase: FlightPhase, verticalRateFpm: Int?): String {
    val rate = formatThousands(abs(verticalRateFpm ?: 0))
    return when (phase) {
        FlightPhase.CLIMB -> stringResource(R.string.phase_climb, rate)
        FlightPhase.DESCENT -> stringResource(R.string.phase_descent, rate)
        FlightPhase.LEVEL -> stringResource(R.string.phase_level)
        FlightPhase.UNKNOWN -> stringResource(R.string.value_unknown)
    }
}

/** Colores semánticos de la fase, todos con contraste AA como texto (DESIGN.md). */
@Composable
@ReadOnlyComposable
fun phaseColor(phase: FlightPhase): Color = when (phase) {
    FlightPhase.CLIMB -> OverHeadTheme.colors.onSuccessContainer
    FlightPhase.DESCENT -> OverHeadTheme.colors.descent
    FlightPhase.LEVEL -> OverHeadTheme.colors.info
    FlightPhase.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
}

@StringRes
fun DataError.messageRes(): Int = when (this) {
    DataError.NoConnection -> R.string.error_no_connection
    DataError.Timeout -> R.string.error_timeout
    DataError.RateLimited -> R.string.error_rate_limited
    is DataError.Server -> R.string.error_server
    DataError.InvalidResponse -> R.string.error_invalid_response
}

@StringRes
fun NearbyError.messageRes(): Int = when (this) {
    is NearbyError.Data -> error.messageRes()

    is NearbyError.Location -> when (error) {
        LocationError.PermissionMissing -> R.string.state_permission_title
        LocationError.Disabled -> R.string.error_location_disabled
        LocationError.Unavailable -> R.string.error_location_unavailable
    }
}

@StringRes
fun InvalidReason.messageRes(): Int = when (this) {
    InvalidReason.TOO_SHORT -> R.string.search_invalid_too_short
    InvalidReason.INVALID_CHARACTERS -> R.string.search_invalid_characters
    InvalidReason.TOO_LONG -> R.string.search_invalid_too_long
}

/** Nombre de la fase («Ascenso»), o `null` si se desconoce. */
@StringRes
fun FlightPhase.nameRes(): Int? = when (this) {
    FlightPhase.CLIMB -> R.string.phase_name_climb
    FlightPhase.DESCENT -> R.string.phase_name_descent
    FlightPhase.LEVEL -> R.string.phase_name_level
    FlightPhase.UNKNOWN -> null
}

@StringRes
fun CardinalDirection.nameRes(): Int = when (this) {
    CardinalDirection.N -> R.string.cardinal_n
    CardinalDirection.NE -> R.string.cardinal_ne
    CardinalDirection.E -> R.string.cardinal_e
    CardinalDirection.SE -> R.string.cardinal_se
    CardinalDirection.S -> R.string.cardinal_s
    CardinalDirection.SW -> R.string.cardinal_sw
    CardinalDirection.W -> R.string.cardinal_w
    CardinalDirection.NW -> R.string.cardinal_nw
}
