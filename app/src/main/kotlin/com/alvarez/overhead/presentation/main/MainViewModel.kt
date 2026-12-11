package com.alvarez.overhead.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.model.Route
import com.alvarez.overhead.domain.query.CallsignQuery
import com.alvarez.overhead.domain.query.InvalidReason
import com.alvarez.overhead.domain.usecase.GetNearbyAircraftUseCase
import com.alvarez.overhead.domain.usecase.GetRouteUseCase
import com.alvarez.overhead.domain.usecase.SearchFlightUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val getNearbyAircraft: GetNearbyAircraftUseCase,
    private val searchFlight: SearchFlightUseCase,
    private val getRoute: GetRouteUseCase,
    private val clock: Clock,
) : ViewModel() {
    private val queryText = MutableStateFlow("")

    // StateFlow con contador, no SharedFlow: un envío nunca se pierde aunque llegue antes que el colector.
    private val submissions = MutableStateFlow<Submission?>(null)
    private val searchRetries = MutableStateFlow(0)
    private val refreshRequests = MutableStateFlow(0)
    private val permission = MutableStateFlow(LocationPermission.UNKNOWN)

    private val radarState: Flow<RadarState> = refreshRequests
        .filter { it > 0 }
        .flatMapLatest { radarUpdates() }
        .scan<RadarUpdate, RadarState>(RadarState.Loading()) { state, update -> state.reduce(update) }

    private val searchState: Flow<SearchState> = merge(
        queryText.debounce { text -> if (CallsignQuery.normalize(text).isEmpty()) 0L else SEARCH_DEBOUNCE_MS },
        submissions.filterNotNull().map { it.text },
    )
        .map { text -> CallsignQuery.parse(text) }
        .distinctUntilChanged()
        .combine(searchRetries) { parsed, _ -> parsed }
        .flatMapLatest { parsed -> searchUpdates(parsed) }
        .scan<SearchUpdate, SearchState>(SearchState.Idle) { state, update -> state.reduce(update) }

    val uiState: StateFlow<MainUiState> =
        combine(queryText, permission, radarState, searchState) { query, perm, radar, search ->
            MainUiState(
                query = query,
                mode = if (CallsignQuery.normalize(query).isEmpty()) MainMode.RADAR else MainMode.SEARCH,
                radar = radar.gatedBy(perm),
                search = search,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

    fun onQueryChange(text: String) {
        queryText.value = text
    }

    fun onSearch() {
        submissions.update { previous -> Submission(queryText.value, id = (previous?.id ?: 0) + 1) }
    }

    fun onRetrySearch() {
        searchRetries.update { it + 1 }
    }

    fun onBackToRadar() {
        queryText.value = ""
    }

    fun onRefresh() {
        if (permission.value == LocationPermission.GRANTED) refreshRequests.update { it + 1 }
    }

    fun onPermissionChecked(granted: Boolean) {
        when {
            granted -> setPermission(LocationPermission.GRANTED)
            permission.value != LocationPermission.PERMANENTLY_DENIED -> setPermission(LocationPermission.REQUIRED)
        }
    }

    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean) {
        setPermission(
            when {
                granted -> LocationPermission.GRANTED
                permanentlyDenied -> LocationPermission.PERMANENTLY_DENIED
                else -> LocationPermission.REQUIRED
            },
        )
    }

    private fun setPermission(status: LocationPermission) {
        val wasGranted = permission.value == LocationPermission.GRANTED
        permission.value = status
        if (status == LocationPermission.GRANTED && !wasGranted) refreshRequests.update { it + 1 }
    }

    private fun radarUpdates(): Flow<RadarUpdate> = channelFlow {
        send(RadarUpdate.Started)
        val slowHints = launchSlowHints { stage -> send(RadarUpdate.Slow(stage)) }
        val nearby = getNearbyAircraft()
        slowHints.cancel()
        when (val result = nearby) {
            is Result.Failure -> send(RadarUpdate.Failed(result.error))

            is Result.Success -> {
                send(RadarUpdate.Loaded(result.value, LocalTime.now(clock)))
                loadRoutes(result.value.flights.mapNotNull { it.aircraft.callsign }) { callsign, route ->
                    send(RadarUpdate.RouteResolved(callsign, route))
                }
            }
        }
    }

    private fun searchUpdates(parsed: Result<CallsignQuery?, InvalidReason>): Flow<SearchUpdate> = channelFlow {
        val query = when (parsed) {
            is Result.Failure -> {
                send(SearchUpdate.Invalid(parsed.error))
                return@channelFlow
            }

            is Result.Success -> parsed.value
        }
        if (query == null) {
            send(SearchUpdate.Cleared)
            return@channelFlow
        }
        send(SearchUpdate.Started)
        val slowHints = launchSlowHints { stage -> send(SearchUpdate.Slow(stage)) }
        val found = searchFlight(query)
        slowHints.cancel()
        when (val result = found) {
            is Result.Failure -> send(SearchUpdate.Failed(result.error))

            is Result.Success -> {
                send(SearchUpdate.Loaded(query.value, result.value))
                loadRoutes(result.value.mapNotNull { it.callsign }) { callsign, route ->
                    send(SearchUpdate.RouteResolved(callsign, route))
                }
            }
        }
    }

    private fun CoroutineScope.loadRoutes(callsigns: List<String>, onResolved: suspend (String, Route?) -> Unit) {
        val permits = Semaphore(MAX_PARALLEL_ROUTES)
        callsigns.distinct().forEach { callsign ->
            launch {
                val result = permits.withPermit { getRoute(callsign) }
                onResolved(callsign, (result as? Result.Success)?.value)
            }
        }
    }

    private fun CoroutineScope.launchSlowHints(onStage: suspend (LoadingStage) -> Unit): Job = launch {
        delay(SLOW_HINT_FIRST_MS)
        onStage(LoadingStage.LOCATING)
        delay(SLOW_HINT_SECOND_MS)
        onStage(LoadingStage.RECEIVING)
    }

    private fun RadarState.gatedBy(permission: LocationPermission): RadarState = when (permission) {
        LocationPermission.UNKNOWN -> RadarState.Loading()
        LocationPermission.REQUIRED -> RadarState.PermissionRequired
        LocationPermission.PERMANENTLY_DENIED -> RadarState.PermissionDenied
        LocationPermission.GRANTED -> this
    }

    private data class Submission(val text: String, val id: Int)

    companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
        const val MAX_PARALLEL_ROUTES = 4
        const val SLOW_HINT_FIRST_MS = 3_000L
        const val SLOW_HINT_SECOND_MS = 3_000L
    }
}
