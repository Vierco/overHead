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

/**
 * Pantalla principal: radar + búsqueda por indicativo (SPEC-0001).
 *
 * **Cancelación por construcción (ADR-0005).** Hay dos flujos independientes, cada uno con
 * `flatMapLatest`: cuando llega una búsqueda (o un refresco) nueva, se cancela la corrutina de la
 * anterior, y con ella su petición HTTP, la espera de ubicación y las rutas pendientes. Una consulta
 * cancelada no puede emitir, así que sus resultados nunca llegan a [uiState].
 */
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

    // --- Radar: cada refresco cancela el anterior ---
    private val radarState: Flow<RadarState> = refreshRequests
        .filter { it > 0 }
        .flatMapLatest { radarUpdates() }
        .scan<RadarUpdate, RadarState>(RadarState.Loading) { state, update -> state.reduce(update) }

    // --- Búsqueda: debounce, IME inmediato, sin repetir la misma query, y cada búsqueda cancela la anterior ---
    private val searchState: Flow<SearchState> = merge(
        queryText.debounce { text -> if (CallsignQuery.normalize(text).isEmpty()) 0L else SEARCH_DEBOUNCE_MS },
        submissions.filterNotNull().map { it.text },
    )
        .map { text -> CallsignQuery.parse(text) }
        .distinctUntilChanged()
        .combine(searchRetries) { parsed, _ -> parsed }
        .flatMapLatest { parsed -> searchUpdates(parsed) }
        .scan<SearchUpdate, SearchState>(SearchState.Idle) { state, update -> state.reduce(update) }

    /**
     * `Eagerly`: los flujos viven lo mismo que el ViewModel (el de la pantalla principal sigue vivo mientras
     * el detalle está abierto), así que al volver se conservan la lista y la búsqueda sin repetir consultas.
     */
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

    /** Acción `Search` del teclado: busca ya, sin esperar al debounce (RF-10). */
    fun onSearch() {
        submissions.update { previous -> Submission(queryText.value, id = (previous?.id ?: 0) + 1) }
    }

    fun onRetrySearch() {
        searchRetries.update { it + 1 }
    }

    /** Vacía la caja: el radar vuelve y la búsqueda en curso se cancela (RF-3). */
    fun onBackToRadar() {
        queryText.value = ""
    }

    /** Deslizar, botón de refresco o Reintentar del radar (RF-8). */
    fun onRefresh() {
        if (permission.value == LocationPermission.GRANTED) refreshRequests.update { it + 1 }
    }

    /**
     * Comprobación del permiso al mostrarse la pantalla o al volver a ella. Si se denegó para siempre y sigue
     * sin concederse, se mantiene «denegado» para ofrecer los ajustes en vez de volver a preguntar.
     */
    fun onPermissionChecked(granted: Boolean) {
        when {
            granted -> setPermission(LocationPermission.GRANTED)
            permission.value != LocationPermission.PERMANENTLY_DENIED -> setPermission(LocationPermission.REQUIRED)
        }
    }

    /** Respuesta al diálogo del sistema. */
    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean) {
        setPermission(
            when {
                granted -> LocationPermission.GRANTED
                permanentlyDenied -> LocationPermission.PERMANENTLY_DENIED
                else -> LocationPermission.REQUIRED
            },
        )
    }

    /** Al pasar a concedido se lanza el primer refresco (SPEC-0001 §Casos borde). */
    private fun setPermission(status: LocationPermission) {
        val wasGranted = permission.value == LocationPermission.GRANTED
        permission.value = status
        if (status == LocationPermission.GRANTED && !wasGranted) refreshRequests.update { it + 1 }
    }

    private fun radarUpdates(): Flow<RadarUpdate> = channelFlow {
        send(RadarUpdate.Started)
        when (val result = getNearbyAircraft()) {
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
        when (val result = searchFlight(query)) {
            is Result.Failure -> send(SearchUpdate.Failed(result.error))

            is Result.Success -> {
                send(SearchUpdate.Loaded(query.value, result.value))
                loadRoutes(result.value.mapNotNull { it.callsign }) { callsign, route ->
                    send(SearchUpdate.RouteResolved(callsign, route))
                }
            }
        }
    }

    /**
     * Rutas de las tarjetas en paralelo, como mucho [MAX_PARALLEL_ROUTES] a la vez (SPEC-0001 RNF-5). Son
     * hijas del flujo de la consulta: si llega otra, se cancelan con ella.
     */
    private fun CoroutineScope.loadRoutes(callsigns: List<String>, onResolved: suspend (String, Route?) -> Unit) {
        val permits = Semaphore(MAX_PARALLEL_ROUTES)
        callsigns.distinct().forEach { callsign ->
            launch {
                val result = permits.withPermit { getRoute(callsign) }
                onResolved(callsign, (result as? Result.Success)?.value)
            }
        }
    }

    private fun RadarState.gatedBy(permission: LocationPermission): RadarState = when (permission) {
        LocationPermission.UNKNOWN -> RadarState.Loading
        LocationPermission.REQUIRED -> RadarState.PermissionRequired
        LocationPermission.PERMANENTLY_DENIED -> RadarState.PermissionDenied
        LocationPermission.GRANTED -> this
    }

    /** Cada pulsación de «Buscar» es distinta (por [id]), aunque el texto se repita. */
    private data class Submission(val text: String, val id: Int)

    companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
        const val MAX_PARALLEL_ROUTES = 4
    }
}
