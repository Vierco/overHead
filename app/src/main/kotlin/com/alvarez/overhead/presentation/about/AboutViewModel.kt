package com.alvarez.overhead.presentation.about

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarez.overhead.domain.usecase.MarkWelcomeSeenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado de la bienvenida / «Acerca de» (SPEC-0003 §Estados de UI). */
@Immutable
data class AboutUiState(
    /** `true`: botón «Comenzar» (primer arranque). `false`: «Volver» (desde el «?»). */
    val firstLaunch: Boolean,
    /** «Bienvenida vista» ya guardada: la UI navega a la pantalla principal. */
    val started: Boolean = false,
)

/**
 * Bienvenida y «Acerca de» (SPEC-0003). El modo llega por la ruta (`AboutRoute.firstLaunch`) vía
 * [SavedStateHandle]. Solo el modo primer arranque escribe, y solo al pulsar «Comenzar» (RN-1, RN-2).
 */
@HiltViewModel
class AboutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val markWelcomeSeen: MarkWelcomeSeenUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AboutUiState(firstLaunch = savedStateHandle.get<Boolean>(FIRST_LAUNCH_ARG) ?: false),
    )
    val uiState: StateFlow<AboutUiState> = _uiState.asStateFlow()

    private var starting = false

    /**
     * «Comenzar»: guarda y **después** avisa a la UI para navegar. Si se navegara antes, el ViewModel se
     * destruiría al quitar la bienvenida de la pila y podría cancelar la escritura. Ignora dobles toques.
     */
    fun onStart() {
        if (!_uiState.value.firstLaunch || starting) return
        starting = true
        viewModelScope.launch {
            markWelcomeSeen()
            _uiState.update { it.copy(started = true) }
        }
    }

    companion object {
        /** Mismo nombre que la propiedad de `AboutRoute`. */
        const val FIRST_LAUNCH_ARG = "firstLaunch"
    }
}
