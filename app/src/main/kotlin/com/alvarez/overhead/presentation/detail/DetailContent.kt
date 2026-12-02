package com.alvarez.overhead.presentation.detail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.alvarez.overhead.R
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.AircraftPhoto
import com.alvarez.overhead.domain.model.CardinalDirection
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.domain.model.Wind
import com.alvarez.overhead.domain.model.knotsToKmh
import com.alvarez.overhead.presentation.components.DetailSkeleton
import com.alvarez.overhead.presentation.components.Pill
import com.alvarez.overhead.presentation.components.RouteSkeleton
import com.alvarez.overhead.presentation.components.SkeletonBlock
import com.alvarez.overhead.presentation.components.StatusMessage
import com.alvarez.overhead.presentation.components.altitudeText
import com.alvarez.overhead.presentation.components.distanceText
import com.alvarez.overhead.presentation.components.formatFlightLevel
import com.alvarez.overhead.presentation.components.formatHeading
import com.alvarez.overhead.presentation.components.formatThousands
import com.alvarez.overhead.presentation.components.formatTwoDecimals
import com.alvarez.overhead.presentation.components.messageRes
import com.alvarez.overhead.presentation.components.nameRes
import com.alvarez.overhead.presentation.components.phaseColor
import com.alvarez.overhead.presentation.components.phaseText
import com.alvarez.overhead.presentation.theme.MonoText
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Radius
import com.alvarez.overhead.presentation.theme.Sizes
import com.alvarez.overhead.presentation.theme.Spacing
import kotlin.math.roundToInt

private const val PHOTO_TILT_DEG = -5.5f
private const val PHOTO_WIDTH_FRACTION = 0.92f
private const val PHOTO_ASPECT = 16f / 9f
private val photoShadow = 18.dp
private val airlineBadgeSize = 52.dp
private val iconCircleSize = 36.dp

/**
 * Detalle de un vuelo sin estado (SPEC-0002, DESIGN.md §Detalle): foto atribuida, tarjeta de ruta y
 * telemetría. La ruta y la foto tienen su propio estado y, si faltan, el resto se ve igual.
 */
@Composable
fun DetailContent(
    state: DetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenPhotoPage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DetailTopBar(title = state.title, onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            when (val aircraft = state.aircraft) {
                AircraftState.Loading -> DetailSkeleton(description = stringResource(R.string.detail_loading))

                AircraftState.NotFound -> StatusMessage(
                    message = stringResource(R.string.detail_not_found),
                    icon = R.drawable.ic_flight,
                )

                is AircraftState.Error -> StatusMessage(
                    message = stringResource(aircraft.error.messageRes()),
                    icon = R.drawable.ic_warning,
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = onRetry,
                )

                is AircraftState.Loaded -> {
                    PhotoCard(photo = state.photo, title = state.title.orEmpty(), onOpenPage = onOpenPhotoPage)
                    RouteCard(detail = aircraft.detail, route = state.route)
                    TelemetryCard(detail = aircraft.detail)
                }
            }
        }
    }
}

@Composable
private fun DetailTopBar(title: String?, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .heightIn(min = Sizes.minTouchTarget),
        ) {
            Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = null)
            Text(text = stringResource(R.string.detail_back), fontWeight = FontWeight.Bold)
        }
        Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.detail_label),
                style = MonoText.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            title?.let {
                Text(
                    text = it,
                    style = MonoText.valueLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
    }
}

// --- Foto ---

@Composable
private fun PhotoCard(photo: SectionState<AircraftPhoto>, title: String, onOpenPage: (String) -> Unit) {
    val available = photo as? SectionState.Available
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = Spacing.md)
                .fillMaxWidth(PHOTO_WIDTH_FRACTION)
                .aspectRatio(PHOTO_ASPECT)
                // Inclinación y sombra decorativas de la maqueta (DESIGN.md §Detalle).
                .graphicsLayer {
                    rotationZ = PHOTO_TILT_DEG
                    shadowElevation = photoShadow.toPx()
                    shape = Radius.medium
                    clip = true
                }
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(if (available != null) Modifier.clickable { onOpenPage(available.value.pageUrl) } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when (photo) {
                is SectionState.Available -> AsyncImage(
                    model = photo.value.imageUrl,
                    contentDescription = stringResource(R.string.detail_photo_a11y, title),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.ic_flight),
                    error = painterResource(R.drawable.ic_flight),
                    modifier = Modifier.fillMaxSize(),
                )

                SectionState.Loading -> SkeletonBlock(modifier = Modifier.fillMaxSize(), shape = Radius.medium)

                SectionState.Unavailable -> PhotoPlaceholder(label = stringResource(R.string.detail_no_photo))
            }
        }
        available?.let {
            // Atribución obligatoria de planespotters.net, siempre junto a la foto (SPEC-0002 RF-4).
            Text(
                text = stringResource(R.string.detail_photo_by, it.value.photographer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .heightIn(min = Sizes.minTouchTarget)
                    .clickable(onClickLabel = stringResource(R.string.detail_photo_open)) {
                        onOpenPage(it.value.pageUrl)
                    }
                    .padding(Spacing.sm),
            )
        }
    }
}

@Composable
private fun PhotoPlaceholder(label: String?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_flight),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Sizes.icon),
        )
        label?.let {
            Text(text = it, style = MonoText.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// --- Ruta e identificación ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteCard(detail: FlightDetailUi, route: SectionState<RouteDetailUi>) {
    DetailCard {
        Column(modifier = Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                AirlineBadge(detail.airlineCode)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    RouteTitle(route)
                    (route as? SectionState.Available)?.value?.let { known ->
                        val originName = known.originName
                        val destinationName = known.destinationName
                        if (originName != null && destinationName != null) {
                            Text(
                                text = stringResource(R.string.detail_route_names, originName, destinationName),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(R.string.detail_route_estimated),
                            style = MonoText.label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                PhaseBadge(detail.phase)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                InfoBox(label = stringResource(R.string.detail_callsign), value = detail.callsign)
                InfoBox(label = stringResource(R.string.detail_registration), value = detail.registration)
                InfoBox(label = stringResource(R.string.detail_squawk), value = detail.squawk)
            }
        }
    }
}

@Composable
private fun RouteTitle(route: SectionState<RouteDetailUi>) {
    val style = MaterialTheme.typography.titleLarge
    when (route) {
        is SectionState.Available -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = route.value.originCode, style = style, color = MaterialTheme.colorScheme.onSurface)
            Text(text = " → ", style = style, color = MaterialTheme.colorScheme.primary)
            Text(text = route.value.destinationCode, style = style, color = MaterialTheme.colorScheme.onSurface)
        }

        SectionState.Loading -> RouteSkeleton(height = Sizes.icon)

        SectionState.Unavailable -> Text(
            text = stringResource(R.string.detail_route_unavailable),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Código ICAO de la aerolínea en texto: sin logos (son marcas registradas, DESIGN.md). */
@Composable
private fun AirlineBadge(airlineCode: String?) {
    Box(
        modifier = Modifier
            .size(airlineBadgeSize)
            .clip(Radius.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(Sizes.border, MaterialTheme.colorScheme.outlineVariant, Radius.small),
        contentAlignment = Alignment.Center,
    ) {
        if (airlineCode != null) {
            Text(text = airlineCode, style = MonoText.value, color = MaterialTheme.colorScheme.onSurface)
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_flight),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Fase con color semántico **y** texto: nunca solo color. */
@Composable
private fun PhaseBadge(phase: FlightPhase) {
    val name = phase.nameRes() ?: return
    val climbing = phase == FlightPhase.CLIMB
    Text(
        text = stringResource(name),
        style = MonoText.label,
        color = phaseColor(phase),
        modifier = Modifier
            .background(
                if (climbing) OverHeadTheme.colors.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                Radius.full,
            )
            .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
    )
}

@Composable
private fun InfoBox(label: String, value: String?) {
    Column(
        modifier = Modifier
            .clip(Radius.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(Sizes.border, MaterialTheme.colorScheme.outlineVariant, Radius.small)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    ) {
        Text(text = label, style = MonoText.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value ?: stringResource(R.string.value_unknown),
            style = MonoText.value,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

// --- Telemetría ---

@Composable
private fun TelemetryCard(detail: FlightDetailUi) {
    DetailCard {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.detail_telemetry_title),
                    style = MonoText.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Pill(stringResource(R.string.detail_frequency))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AltitudeRow(detail)
            SpeedRow(detail)
            detail.distanceKm?.let { DistanceRow(it) }
            HeadingRow(detail)
            TelemetryRow(
                icon = R.drawable.ic_info,
                label = stringResource(R.string.detail_identification),
                value = detail.registration ?: stringResource(R.string.value_unknown),
                detail = stringResource(
                    R.string.detail_identification_hint,
                    detail.typeCode ?: stringResource(R.string.value_unknown),
                    detail.hex,
                ),
            )
        }
    }
}

@Composable
private fun AltitudeRow(detail: FlightDetailUi) {
    val phaseName = detail.phase.nameRes()?.let { stringResource(it) }
    TelemetryRow(
        icon = R.drawable.ic_height,
        label = stringResource(R.string.detail_altitude),
        value = if (detail.onGround) stringResource(R.string.detail_on_ground) else altitudeText(detail.altitudeFeet),
        detail = listOfNotNull(phaseText(detail.phase, detail.verticalRateFpm), phaseName).joinToString(" · "),
        detailColor = phaseColor(detail.phase),
        badge = detail.altitudeFeet?.let { stringResource(R.string.unit_flight_level, formatFlightLevel(it)) },
    )
}

@Composable
private fun SpeedRow(detail: FlightDetailUi) {
    val value = detail.groundSpeedKt?.let { knots ->
        stringResource(
            R.string.detail_speed_value,
            formatThousands(knots.roundToInt()),
            formatThousands(knotsToKmh(knots).roundToInt()),
        )
    } ?: stringResource(R.string.value_unknown)
    val extras = listOfNotNull(
        detail.mach?.let { stringResource(R.string.detail_mach, formatTwoDecimals(it)) },
        detail.wind?.let { windText(it) },
    )
    TelemetryRow(
        icon = R.drawable.ic_speed,
        label = stringResource(R.string.detail_ground_speed),
        value = value,
        detail = extras.joinToString(" · ").ifEmpty { null },
        badge = detail.trueAirspeedKt?.let { stringResource(R.string.detail_tas, formatThousands(it)) },
    )
}

@Composable
private fun windText(wind: Wind): String =
    stringResource(R.string.detail_wind, formatHeading(wind.directionDeg.toDouble()), formatThousands(wind.speedKt))

@Composable
private fun DistanceRow(distanceKm: Double) {
    TelemetryRow(
        icon = R.drawable.ic_my_location,
        label = stringResource(R.string.detail_distance),
        value = distanceText(distanceKm),
        detail = stringResource(R.string.detail_distance_hint),
        highlighted = true,
    )
}

@Composable
private fun HeadingRow(detail: FlightDetailUi) {
    val heading = detail.headingDeg
    TelemetryRow(
        icon = R.drawable.ic_navigation,
        label = stringResource(R.string.detail_heading),
        value = heading?.let {
            stringResource(
                R.string.detail_heading_value,
                formatHeading(it),
                stringResource(CardinalDirection.fromDegrees(it).nameRes()),
            )
        } ?: stringResource(R.string.value_unknown),
        detail = heading?.let {
            stringResource(
                if (detail.isMagneticHeading) R.string.detail_heading_magnetic else R.string.detail_heading_track,
            )
        },
    )
}

/** Fila de telemetría (DESIGN.md §Detalle): icono en círculo, etiqueta, valor grande, detalle y distintivo. */
@Composable
private fun TelemetryRow(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    detail: String? = null,
    detailColor: Color = Color.Unspecified,
    badge: String? = null,
    highlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val iconBackground = if (highlighted) colors.surface else colors.surfaceVariant
    val iconTint = if (highlighted) colors.primary else colors.onSurfaceVariant
    val labelColor = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariant
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (highlighted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(iconCircleSize)
                    .background(iconBackground, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(Sizes.iconSmall),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MonoText.label,
                        color = labelColor,
                        modifier = Modifier.weight(1f),
                    )
                    badge?.let { Pill(it) }
                }
                Text(text = value, style = MonoText.valueLarge, color = MaterialTheme.colorScheme.onSurface)
                detail?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = detailColor.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant },
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Radius.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant),
    ) {
        content()
    }
}

// --- Previews ---

@Preview(showSystemUi = true)
@Composable
private fun DetailLoadedPreview() {
    OverHeadTheme {
        DetailContent(
            state = DetailPreviewData.loaded,
            onBack = {},
            onRetry = {},
            onOpenPhotoPage = {},
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun DetailErrorPreview() {
    OverHeadTheme {
        DetailContent(
            state = DetailUiState(aircraft = AircraftState.Error(DataError.NoConnection)),
            onBack = {},
            onRetry = {},
            onOpenPhotoPage = {},
        )
    }
}
