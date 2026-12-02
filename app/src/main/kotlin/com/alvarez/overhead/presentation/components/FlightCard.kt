package com.alvarez.overhead.presentation.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.alvarez.overhead.R
import com.alvarez.overhead.domain.model.FlightPhase
import com.alvarez.overhead.presentation.main.FlightCardUi
import com.alvarez.overhead.presentation.main.PreviewData
import com.alvarez.overhead.presentation.main.RouteUi
import com.alvarez.overhead.presentation.theme.MonoText
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Radius
import com.alvarez.overhead.presentation.theme.Sizes
import com.alvarez.overhead.presentation.theme.Spacing

private const val ICON_POINTING_RIGHT = 90f

/**
 * Tarjeta de un vuelo (DESIGN.md §FlightCard). Toda la tarjeta es un único botón para TalkBack, con una
 * descripción completa y en unidades habladas. El más cercano del radar lleva la cinta «En cabecera».
 */
@Composable
fun FlightCard(card: FlightCardUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = cardDescription(card)
    val clickLabel = stringResource(R.string.card_a11y_click)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.medium)
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
        shape = Radius.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (card.isHeader) Sizes.borderHighlighted else Sizes.border,
            color = if (card.isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (card.isHeader) HeaderRibbon(card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouchTarget)
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                TypeBox(card)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    TitleRow(card)
                    listOfNotNull(card.airlineCode, card.registration).takeIf { it.isNotEmpty() }?.let { parts ->
                        Text(
                            text = parts.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TelemetryRow(card, modifier = Modifier.padding(top = Spacing.sm))
                }
            }
        }
    }
}

@Composable
private fun HeaderRibbon(card: FlightCardUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.card_header),
            style = MonoText.label,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.weight(1f),
        )
        card.altitudeFeet?.let {
            Text(
                text = stringResource(R.string.unit_flight_level, formatFlightLevel(it)),
                style = MonoText.label,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun TypeBox(card: FlightCardUi) {
    Column(
        modifier = Modifier
            .sizeIn(minWidth = Sizes.cardTypeBoxWidth, minHeight = Sizes.cardTypeBoxHeight)
            .clip(Radius.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(Sizes.border, MaterialTheme.colorScheme.outlineVariant, Radius.small)
            .padding(Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs, Alignment.CenterVertically),
    ) {
        Text(
            text = card.typeCode ?: stringResource(R.string.value_unknown),
            style = MonoText.value,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            painter = painterResource(R.drawable.ic_flight),
            contentDescription = null,
            tint = if (card.isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .size(Sizes.icon)
                .rotate(ICON_POINTING_RIGHT),
        )
        card.airlineCode?.let {
            Text(text = it, style = MonoText.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TitleRow(card: FlightCardUi) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) { RouteTitle(card) }
        card.callsign?.let { callsign ->
            Text(
                text = callsign,
                style = MonoText.value,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(Radius.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(Sizes.border, MaterialTheme.colorScheme.outlineVariant, Radius.small)
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
            )
        }
    }
}

@Composable
private fun RouteTitle(card: FlightCardUi) {
    val style = MaterialTheme.typography.titleMedium
    when (val route = card.route) {
        is RouteUi.Known -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = route.origin, style = style, color = MaterialTheme.colorScheme.onSurface)
            Text(text = " → ", style = style, color = MaterialTheme.colorScheme.primary)
            Text(text = route.destination, style = style, color = MaterialTheme.colorScheme.onSurface)
        }

        RouteUi.Loading -> Text(
            text = stringResource(R.string.card_route_loading),
            style = style,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        RouteUi.Unknown -> Text(
            text = card.callsign ?: card.registration ?: card.hex,
            style = style,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Datos del vuelo con el ancho de su contenido. Si no caben en una línea (pantalla estrecha o letra grande
 * del sistema), pasan a la siguiente en lugar de partirse a media palabra.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelemetryRow(card: FlightCardUi, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Telemetry(stringResource(R.string.card_altitude), altitudeText(card.altitudeFeet))
        Telemetry(stringResource(R.string.card_speed), speedText(card.groundSpeedKt))
        card.distanceKm?.let { km ->
            Telemetry(
                label = stringResource(R.string.card_distance),
                value = distanceText(km),
                valueColor = if (card.isHeader) MaterialTheme.colorScheme.primary else Color.Unspecified,
            )
        }
        Telemetry(
            label = stringResource(R.string.card_phase),
            value = phaseText(card.phase, card.verticalRateFpm),
            valueColor = phaseColor(card.phase),
        )
    }
}

@Composable
private fun Telemetry(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Column {
        Text(text = label, style = MonoText.label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            text = value,
            style = MonoText.value,
            color = valueColor.takeOrElse { MaterialTheme.colorScheme.onSurface },
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** «IBE0654, de MAD a BIO, 4.900 pies, 235 nudos, a 4,6 kilómetros, en ascenso». */
@Composable
private fun cardDescription(card: FlightCardUi): String {
    val parts = buildList {
        add(card.callsign ?: card.registration ?: card.hex)
        if (card.isHeader) add(stringResource(R.string.card_a11y_header))
        (card.route as? RouteUi.Known)?.let { add(stringResource(R.string.card_a11y_route, it.origin, it.destination)) }
        card.typeCode?.let { add(it) }
        card.altitudeFeet?.let { add(stringResource(R.string.card_a11y_altitude, formatThousands(it))) }
        card.groundSpeedKt?.let { add(stringResource(R.string.card_a11y_speed, formatThousands(it))) }
        card.distanceKm?.let { add(stringResource(R.string.card_a11y_distance, formatOneDecimal(it))) }
        when (card.phase) {
            FlightPhase.CLIMB -> add(stringResource(R.string.card_a11y_climb))
            FlightPhase.DESCENT -> add(stringResource(R.string.card_a11y_descent))
            FlightPhase.LEVEL -> add(stringResource(R.string.card_a11y_level))
            FlightPhase.UNKNOWN -> Unit
        }
    }
    return parts.joinToString(", ")
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun FlightCardHeaderPreview() {
    OverHeadTheme { FlightCard(card = PreviewData.radarFlights.first(), onClick = {}) }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun FlightCardSearchPreview() {
    OverHeadTheme { FlightCard(card = PreviewData.searchFlight, onClick = {}) }
}
