package com.alvarez.overhead.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarez.overhead.domain.usecase.IsWelcomeSeenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Decide la pantalla inicial (SPEC-0003 RF-1 y RF-4): la bienvenida si aún no se ha visto o la principal.
 * Lee DataStore fuera del hilo principal; mientras tanto [startDestination] es `null` y el NavHost no se
 * compone, así que se ve el fondo de la ventana (mismo color que la app) y no hay parpadeo.
 */
@HiltViewModel
class RootViewModel @Inject constructor(isWelcomeSeen: IsWelcomeSeenUseCase) : ViewModel() {
    private val _startDestination = MutableStateFlow<Any?>(null)
    val startDestination: StateFlow<Any?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            _startDestination.value = if (isWelcomeSeen()) MainRoute else AboutRoute(firstLaunch = true)
        }
    }
}
