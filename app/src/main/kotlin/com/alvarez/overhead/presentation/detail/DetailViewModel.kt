package com.alvarez.overhead.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DetailError
import com.alvarez.overhead.domain.usecase.GetAircraftUseCase
import com.alvarez.overhead.domain.usecase.GetPhotoUseCase
import com.alvarez.overhead.domain.usecase.GetRouteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getAircraft: GetAircraftUseCase,
    private val getRoute: GetRouteUseCase,
    private val getPhoto: GetPhotoUseCase,
) : ViewModel() {
    private val hex: String = savedStateHandle.get<String>(HEX_ARG).orEmpty()

    private val loadRequests = MutableStateFlow(1)

    val uiState: StateFlow<DetailUiState> = loadRequests
        .flatMapLatest { loadUpdates() }
        .scan(DetailUiState()) { state, update -> state.reduce(update) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DetailUiState())

    fun onRetry() {
        loadRequests.update { it + 1 }
    }

    private fun loadUpdates(): Flow<DetailUpdate> = channelFlow {
        send(DetailUpdate.Started)
        when (val result = getAircraft(hex)) {
            is Result.Failure -> send(
                when (val error = result.error) {
                    DetailError.NotFound -> DetailUpdate.NotFound
                    is DetailError.Data -> DetailUpdate.Failed(error.error)
                },
            )

            is Result.Success -> {
                val aircraft = result.value.aircraft
                send(DetailUpdate.Loaded(result.value))
                launch {
                    val route = aircraft.callsign?.let { getRoute(it) }
                    send(DetailUpdate.RouteResolved((route as? Result.Success)?.value))
                }
                launch {
                    val photo = getPhoto(aircraft.hex)
                    send(DetailUpdate.PhotoResolved((photo as? Result.Success)?.value))
                }
            }
        }
    }

    companion object {
        const val HEX_ARG = "hex"
    }
}
