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

@Immutable
data class AboutUiState(val firstLaunch: Boolean, val started: Boolean = false)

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

    fun onStart() {
        if (!_uiState.value.firstLaunch || starting) return
        starting = true
        viewModelScope.launch {
            markWelcomeSeen()
            _uiState.update { it.copy(started = true) }
        }
    }

    companion object {
        const val FIRST_LAUNCH_ARG = "firstLaunch"
    }
}
