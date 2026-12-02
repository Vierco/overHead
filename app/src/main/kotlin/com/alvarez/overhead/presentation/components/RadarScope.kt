package com.alvarez.overhead.presentation.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alvarez.overhead.R
import com.alvarez.overhead.presentation.main.FlightCardUi
import com.alvarez.overhead.presentation.main.PreviewData
import com.alvarez.overhead.presentation.theme.MonoText
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Radius
import com.alvarez.overhead.presentation.theme.Sizes
import com.alvarez.overhead.presentation.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val INNER_RING = 0.25f
private val OUTER_RINGS = listOf(0.55f, 0.85f, 1f)
private const val SWEEP_PERIOD_MS = 4_000
private const val DRIFT_PERIOD_MS = 2_500
private const val HALO_ALPHA = 0.2f
private const val SWEEP_ALPHA = 0.35f
private val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

/**
 * Radar esquemático (DESIGN.md §RadarScope, SPEC-0001 RF-6).
 *
 * Cada avión se sitúa por `dir` (ángulo) y `dst / radio` (distancia). El barrido y la deriva de los puntos
 * son **decorativos**: no representan la posición real y se desactivan si el sistema tiene las animaciones
 * quitadas. Las animaciones solo se leen dentro del `Canvas`, así que redibujan sin recomponer la lista.
 * Para TalkBack es un único elemento con un resumen; la lista de tarjetas es la vía accesible.
 */
@Composable
fun RadarScope(
    flights: List<FlightCardUi>,
    radiusKm: Int,
    onFlightClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RadarColors(
        zenith = MaterialTheme.colorScheme.primaryContainer,
        zenithBorder = MaterialTheme.colorScheme.outlineVariant,
        grid = MaterialTheme.colorScheme.outline,
        highlight = MaterialTheme.colorScheme.primary,
        aircraft = MaterialTheme.colorScheme.onSurfaceVariant,
        user = MaterialTheme.colorScheme.onSurface,
        surface = MaterialTheme.colorScheme.surface,
    )
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MonoText.label.copy(color = MaterialTheme.colorScheme.onSurface)
    val motion = rememberRadarMotion()
    val placed = flights.filter { it.distanceKm != null && it.bearingDeg != null }
    val summary = radarSummary(placed, radiusKm)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.radarHeight)
            .clearAndSetSemantics { contentDescription = summary },
        shape = Radius.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.lg)
                    .pointerInput(placed, radiusKm) {
                        detectTapGestures { tap ->
                            val geometry = RadarGeometry(Size(size.width.toFloat(), size.height.toFloat()))
                            placed.minByOrNull { (geometry.positionOf(it, radiusKm) - tap).getDistance() }
                                ?.takeIf { (geometry.positionOf(it, radiusKm) - tap).getDistance() <= 32.dp.toPx() }
                                ?.let { onFlightClick(it.hex) }
                        }
                    },
            ) {
                val geometry = RadarGeometry(size)
                drawGrid(geometry, colors)
                drawSweep(geometry, colors, motion.sweepDeg.value)
                drawAircraft(geometry, placed, radiusKm, colors, motion.drift.value, textMeasurer, labelStyle)
                drawUser(geometry, colors)
            }
            CardinalLabels()
            RadarBadges(placed.firstOrNull { it.isHeader }, radiusKm)
        }
    }
}

private data class RadarColors(
    val zenith: Color,
    val zenithBorder: Color,
    val grid: Color,
    val highlight: Color,
    val aircraft: Color,
    val user: Color,
    val surface: Color,
)

private class RadarMotion(val sweepDeg: State<Float>, val drift: State<Float>)

/** Animación decorativa, salvo que el usuario haya desactivado las animaciones del sistema. */
@Composable
private fun rememberRadarMotion(): RadarMotion {
    val context = LocalContext.current
    val enabled = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    if (!enabled) {
        return remember { RadarMotion(mutableFloatStateOf(0f), mutableFloatStateOf(0f)) }
    }
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(SWEEP_PERIOD_MS, easing = LinearEasing)),
        label = "sweep",
    )
    val drift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DRIFT_PERIOD_MS), RepeatMode.Reverse),
        label = "drift",
    )
    return remember(sweep, drift) { RadarMotion(sweep, drift) }
}

/** Geometría compartida por el dibujo y la detección de toques. */
private class RadarGeometry(size: Size) {
    val center = Offset(size.width / 2, size.height / 2)
    val radius = min(size.width, size.height) / 2

    /** Rumbo en grados desde el norte, en sentido horario. */
    fun pointAt(bearingDeg: Double, fraction: Float): Offset {
        val radians = bearingDeg * PI / 180
        val distance = radius * fraction
        return center + Offset((sin(radians) * distance).toFloat(), (-cos(radians) * distance).toFloat())
    }

    fun positionOf(flight: FlightCardUi, radiusKm: Int): Offset {
        val fraction = ((flight.distanceKm ?: 0.0) / radiusKm).toFloat().coerceIn(0f, 1f)
        return pointAt(flight.bearingDeg ?: 0.0, fraction)
    }
}

private fun DrawScope.drawGrid(geometry: RadarGeometry, colors: RadarColors) {
    drawCircle(color = colors.zenith, radius = geometry.radius * INNER_RING, center = geometry.center)
    drawCircle(
        color = colors.zenithBorder,
        radius = geometry.radius * INNER_RING,
        center = geometry.center,
        style = Stroke(width = 1.5.dp.toPx()),
    )
    OUTER_RINGS.forEach { ring ->
        drawCircle(
            color = colors.grid,
            radius = geometry.radius * ring,
            center = geometry.center,
            style = Stroke(width = 1.dp.toPx(), pathEffect = dash),
        )
    }
    listOf(0.0, 90.0).forEach { bearing ->
        drawLine(
            color = colors.grid,
            start = geometry.pointAt(bearing, 1f),
            end = geometry.pointAt(bearing + 180, 1f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash,
        )
    }
}

private fun DrawScope.drawSweep(geometry: RadarGeometry, colors: RadarColors, sweepDeg: Float) {
    drawLine(
        color = colors.highlight.copy(alpha = SWEEP_ALPHA),
        start = geometry.center,
        end = geometry.pointAt(sweepDeg.toDouble(), 1f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawAircraft(
    geometry: RadarGeometry,
    flights: List<FlightCardUi>,
    radiusKm: Int,
    colors: RadarColors,
    drift: Float,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val usedLabels = mutableListOf<Rect>()
    // El destacado se dibuja el último para que quede por encima.
    flights.sortedBy { it.isHeader }.forEach { flight ->
        val heading = flight.trackDeg ?: 0.0
        val driftOffset = unit(heading) * (drift * 3.dp.toPx())
        val position = geometry.positionOf(flight, radiusKm) + driftOffset
        val color = if (flight.isHeader) colors.highlight else colors.aircraft
        if (flight.isHeader) {
            drawCircle(color = colors.highlight.copy(alpha = HALO_ALPHA), radius = 18.dp.toPx(), center = position)
        }
        drawCircle(color = color, radius = (if (flight.isHeader) 6.dp else 4.dp).toPx(), center = position)
        drawLine(
            color = color,
            start = position,
            end = position + unit(heading) * (if (flight.isHeader) 22.dp else 12.dp).toPx(),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        val label = radarLabel(flight) ?: return@forEach
        val layout = textMeasurer.measure(label, labelStyle)
        val topLeft = position + Offset(10.dp.toPx(), -layout.size.height - 4.dp.toPx())
        val rect = Rect(topLeft, Size(layout.size.width.toFloat(), layout.size.height.toFloat()))
        if (usedLabels.none { it.overlaps(rect) }) {
            usedLabels += rect
            drawText(layout, topLeft = topLeft)
        }
    }
}

private fun DrawScope.drawUser(geometry: RadarGeometry, colors: RadarColors) {
    drawCircle(color = colors.user, radius = 5.dp.toPx(), center = geometry.center)
    drawCircle(color = colors.surface, radius = 2.dp.toPx(), center = geometry.center)
}

private fun unit(bearingDeg: Double): Offset {
    val radians = bearingDeg * PI / 180
    return Offset(sin(radians).toFloat(), (-cos(radians)).toFloat())
}

private fun radarLabel(flight: FlightCardUi): String? {
    val name = flight.callsign ?: flight.registration ?: return null
    val level = flight.altitudeFeet?.let { formatFlightLevel(it) } ?: return name
    return "$name FL$level"
}

@Composable
private fun radarSummary(flights: List<FlightCardUi>, radiusKm: Int): String {
    val nearest = flights.firstOrNull { it.isHeader } ?: flights.firstOrNull()
    if (nearest == null) return stringResource(R.string.radar_a11y_empty, radiusKm)
    return pluralStringResource(
        R.plurals.radar_a11y,
        flights.size,
        flights.size,
        radiusKm,
        nearest.callsign ?: nearest.registration ?: nearest.hex,
        formatOneDecimal(nearest.distanceKm ?: 0.0),
    )
}

@Composable
private fun CardinalLabels() {
    val style = MonoText.label
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = Modifier.fillMaxSize().padding(Spacing.sm)) {
        listOf(
            R.string.radar_north to Alignment.TopCenter,
            R.string.radar_south to Alignment.BottomCenter,
            R.string.radar_west to Alignment.CenterStart,
            R.string.radar_east to Alignment.CenterEnd,
        ).forEach { (label, alignment) ->
            Text(stringResource(label), style = style, color = color, modifier = Modifier.align(alignment))
        }
    }
}

@Composable
private fun RadarBadges(header: FlightCardUi?, radiusKm: Int) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
        Row(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)) {
            Pill(stringResource(R.string.radar_range_badge, radiusKm))
            Box(modifier = Modifier.weight(1f))
            header?.bearingDeg?.let { Pill(stringResource(R.string.radar_azimuth_badge, formatHeading(it))) }
        }
    }
}

/** Píldora de texto monoespaciado sobre `surfaceVariant` (DESIGN.md). */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MonoText.label,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, Radius.full)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun RadarScopePreview() {
    OverHeadTheme {
        RadarScope(
            flights = PreviewData.radarFlights,
            radiusKm = 50,
            onFlightClick = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
