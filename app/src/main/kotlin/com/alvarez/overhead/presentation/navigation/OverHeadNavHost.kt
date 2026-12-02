package com.alvarez.overhead.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alvarez.overhead.presentation.about.AboutScreen
import com.alvarez.overhead.presentation.detail.DetailScreen
import com.alvarez.overhead.presentation.main.MainScreen

/**
 * Grafo de navegación: bienvenida/«Acerca de», pantalla principal y detalle. No se compone hasta saber la
 * pantalla inicial (ver [RootViewModel]).
 */
@Composable
fun OverHeadNavHost(modifier: Modifier = Modifier, rootViewModel: RootViewModel = hiltViewModel()) {
    val startDestination by rootViewModel.startDestination.collectAsStateWithLifecycle()
    val start = startDestination ?: return
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = start, modifier = modifier) {
        composable<AboutRoute> { entry ->
            AboutScreen(
                // Tras «Comenzar», la bienvenida sale de la pila: «atrás» en el radar cierra la app.
                onStarted = {
                    navController.navigate(MainRoute) { popUpTo<AboutRoute> { inclusive = true } }
                },
                onBack = { if (entry.isResumed()) navController.popBackStack() },
            )
        }
        composable<MainRoute> { entry ->
            MainScreen(
                // Evita abrir dos pantallas con un doble toque durante la transición.
                onFlightClick = { hex -> if (entry.isResumed()) navController.navigate(DetailRoute(hex)) },
                onAboutClick = { if (entry.isResumed()) navController.navigate(AboutRoute(firstLaunch = false)) },
            )
        }
        // El DetailViewModel lee el hex de su SavedStateHandle: la ruta no lleva nada más (AGENTS.md §5).
        composable<DetailRoute> { entry ->
            DetailScreen(onBack = { if (entry.isResumed()) navController.popBackStack() })
        }
    }
}

private fun NavBackStackEntry.isResumed(): Boolean = lifecycle.currentState == Lifecycle.State.RESUMED
