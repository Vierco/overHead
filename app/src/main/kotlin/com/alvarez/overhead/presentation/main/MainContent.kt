package com.alvarez.overhead.presentation.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.alvarez.overhead.R
import com.alvarez.overhead.domain.error.DataError
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.NearbyArea
import com.alvarez.overhead.presentation.components.CallsignSearchField
import com.alvarez.overhead.presentation.components.FlightCard
import com.alvarez.overhead.presentation.components.LoadingCards
import com.alvarez.overhead.presentation.components.OverHeadLogo
import com.alvarez.overhead.presentation.components.Pill
import com.alvarez.overhead.presentation.components.RadarScope
import com.alvarez.overhead.presentation.components.StatusMessage
import com.alvarez.overhead.presentation.components.formatCoordinates
import com.alvarez.overhead.presentation.components.formatTime
import com.alvarez.overhead.presentation.components.messageRes
import com.alvarez.overhead.presentation.theme.MonoText
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Sizes
import com.alvarez.overhead.presentation.theme.Spacing

private const val RADIUS_KM = NearbyArea.DEFAULT_RADIUS_KM
private const val RADAR_SKELETON_CARDS = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    state: MainUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRetrySearch: () -> Unit,
    onBackToRadar: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onFlightClick: (hex: String) -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val hideKeyboard = {
        keyboard?.hide()
        focusManager.clearFocus()
    }
    val radarMode = state.mode == MainMode.RADAR
    val radarSuccess = state.radar as? RadarState.Success

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MainHeader(
                updatedAt = radarSuccess?.updatedAt?.let { formatTime(it) },
                center = state.radar.center()?.let { formatCoordinates(it) },
                refreshEnabled = radarMode && state.radar.canRefresh(),
                onRefresh = onRefresh,
                onAboutClick = onAboutClick,
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = radarMode && radarSuccess?.isRefreshing == true,
            onRefresh = { if (radarMode) onRefresh() },
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item(key = "radar") {
                    Column {
                        AnimatedVisibility(
                            visible = radarMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            RadarScope(
                                flights = radarSuccess?.flights.orEmpty(),
                                radiusKm = RADIUS_KM,
                                onFlightClick = onFlightClick,
                            )
                        }
                        AnimatedVisibility(visible = !radarMode, enter = fadeIn(), exit = fadeOut()) {
                            BackToRadarButton(
                                onClick = {
                                    hideKeyboard()
                                    onBackToRadar()
                                },
                            )
                        }
                    }
                }
                item(key = "search") {
                    CallsignSearchField(
                        query = state.query,
                        invalidReason = (state.search as? SearchState.Invalid)?.reason,
                        isSearching = !radarMode && state.search is SearchState.Loading,
                        onQueryChange = onQueryChange,
                        onSearch = {
                            hideKeyboard()
                            onSearch()
                        },
                        onClear = onBackToRadar,
                    )
                }
                if (radarMode) {
                    radarItems(state.radar, onRefresh, onRequestPermission, onOpenSettings, onFlightClick)
                } else {
                    searchItems(state.search, onRetrySearch, onFlightClick)
                }
                item(key = "attribution") {
                    Text(
                        text = stringResource(R.string.attribution_adsblol),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.sm),
                    )
                }
            }
        }
    }
}

private fun RadarState.center(): GeoPoint? = when (this) {
    is RadarState.Success -> center
    is RadarState.Empty -> center
    else -> null
}

private fun RadarState.canRefresh(): Boolean =
    this !is RadarState.PermissionRequired && this !is RadarState.PermissionDenied

@StringRes
private fun LoadingStage.labelRes(): Int? = when (this) {
    LoadingStage.INITIAL -> null
    LoadingStage.LOCATING -> R.string.loading_slow_locating
    LoadingStage.RECEIVING -> R.string.loading_slow_receiving
}

private fun LazyListScope.radarItems(
    radar: RadarState,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onFlightClick: (String) -> Unit,
) {
    when (radar) {
        is RadarState.Success -> {
            item(key = "section") {
                SectionHeader(
                    title = stringResource(R.string.section_overhead),
                    count = pluralStringResource(R.plurals.section_in_range, radar.flights.size, radar.flights.size),
                    updatedAt = formatTime(radar.updatedAt),
                )
            }
            items(radar.flights, key = { it.hex }) { card ->
                FlightCard(card = card, onClick = { onFlightClick(card.hex) })
            }
        }

        RadarState.PermissionRequired -> item(key = "state") {
            StatusMessage(
                message = stringResource(R.string.state_permission_title),
                icon = R.drawable.ic_location,
                actionLabel = stringResource(R.string.state_permission_action),
                onAction = onRequestPermission,
            )
        }

        RadarState.PermissionDenied -> item(key = "state") {
            StatusMessage(
                message = stringResource(R.string.state_permission_denied_title),
                icon = R.drawable.ic_location,
                actionLabel = stringResource(R.string.state_permission_denied_action),
                onAction = onOpenSettings,
            )
        }

        is RadarState.Loading -> item(key = "state") {
            LoadingCards(
                description = stringResource(R.string.state_loading),
                count = RADAR_SKELETON_CARDS,
                label = radar.stage.labelRes()?.let { stringResource(it) },
            )
        }

        is RadarState.Empty -> item(key = "state") {
            StatusMessage(
                message = stringResource(R.string.state_empty),
                icon = R.drawable.ic_radar,
                actionLabel = stringResource(R.string.action_refresh),
                onAction = onRefresh,
            )
        }

        is RadarState.Error -> item(key = "state") {
            StatusMessage(
                message = stringResource(radar.error.messageRes()),
                icon = R.drawable.ic_warning,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRefresh,
            )
        }
    }
}

private fun LazyListScope.searchItems(search: SearchState, onRetrySearch: () -> Unit, onFlightClick: (String) -> Unit) {
    when (search) {
        is SearchState.Success -> {
            item(key = "section") {
                SectionHeader(
                    title = stringResource(R.string.section_results),
                    count = pluralStringResource(R.plurals.section_flights, search.flights.size, search.flights.size),
                    updatedAt = null,
                )
            }
            items(search.flights, key = { it.hex }) { card ->
                FlightCard(card = card, onClick = { onFlightClick(card.hex) })
            }
        }

        is SearchState.Empty -> item(key = "state") {
            StatusMessage(
                message = stringResource(R.string.search_empty_title, search.callsign),
                icon = R.drawable.ic_flight,
                hint = stringResource(R.string.search_empty_hint),
            )
        }

        is SearchState.Error -> item(key = "state") {
            StatusMessage(
                message = stringResource(search.error.messageRes()),
                icon = R.drawable.ic_warning,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetrySearch,
            )
        }

        is SearchState.Loading -> item(key = "state") {
            LoadingCards(
                description = stringResource(R.string.search_loading),
                count = 1,
                label = search.stage.labelRes()?.let { stringResource(it) },
            )
        }

        SearchState.Idle, is SearchState.Invalid -> Unit
    }
}

@Composable
private fun MainHeader(
    updatedAt: String?,
    center: String?,
    refreshEnabled: Boolean,
    onRefresh: () -> Unit,
    onAboutClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                OverHeadLogo()
                updatedAt?.let { Pill(stringResource(R.string.header_updated, it)) }
            }
            Text(
                text = center?.let { stringResource(R.string.header_position_range, it, RADIUS_KM) }
                    ?: stringResource(R.string.header_range, RADIUS_KM),
                style = MonoText.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HeaderIconButton(
            icon = R.drawable.ic_help,
            contentDescription = stringResource(R.string.action_about),
            onClick = onAboutClick,
        )
        HeaderIconButton(
            icon = R.drawable.ic_refresh,
            contentDescription = stringResource(R.string.action_refresh),
            onClick = onRefresh,
            enabled = refreshEnabled,
        )
    }
}

@Composable
private fun HeaderIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(Sizes.minTouchTarget)
            .border(BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant), CircleShape),
    ) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription)
    }
}

@Composable
private fun SectionHeader(title: String, count: String, updatedAt: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Pill(count)
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            updatedAt?.let {
                Text(text = it, style = MonoText.valueLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = stringResource(R.string.section_updated),
                    style = MonoText.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BackToRadarButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouchTarget),
    ) {
        Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = null)
        Text(text = stringResource(R.string.back_to_radar), modifier = Modifier.padding(start = Spacing.sm))
    }
}

@Preview(showSystemUi = true)
@Composable
private fun MainRadarPreview() {
    OverHeadTheme { PreviewMain(PreviewData.radarSuccess) }
}

@Preview(showSystemUi = true)
@Composable
private fun MainPermissionPreview() {
    OverHeadTheme { PreviewMain(MainUiState(radar = RadarState.PermissionRequired)) }
}

@Preview(showSystemUi = true)
@Composable
private fun MainSearchEmptyPreview() {
    OverHeadTheme {
        PreviewMain(MainUiState(query = "IB3412", mode = MainMode.SEARCH, search = SearchState.Empty("IB3412")))
    }
}

@Preview(showSystemUi = true)
@Composable
private fun MainSearchErrorPreview() {
    OverHeadTheme {
        PreviewMain(
            MainUiState(query = "IBE0654", mode = MainMode.SEARCH, search = SearchState.Error(DataError.RateLimited)),
        )
    }
}

@Composable
private fun PreviewMain(state: MainUiState) {
    MainContent(
        state = state,
        onQueryChange = {},
        onSearch = {},
        onRetrySearch = {},
        onBackToRadar = {},
        onRefresh = {},
        onRequestPermission = {},
        onOpenSettings = {},
        onFlightClick = {},
        onAboutClick = {},
    )
}
