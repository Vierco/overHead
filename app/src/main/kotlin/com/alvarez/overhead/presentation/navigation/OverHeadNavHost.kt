package com.alvarez.overhead.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alvarez.overhead.presentation.detail.DetailScreen
import com.alvarez.overhead.presentation.main.MainScreen

/** Grafo de navegación: pantalla principal y detalle. */
@Composable
fun OverHeadNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = MainRoute, modifier = modifier) {
        composable<MainRoute> { entry ->
            MainScreen(
                onFlightClick = { hex ->
                    // Evita abrir dos detalles con un doble toque durante la transición.
                    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.navigate(DetailRoute(hex))
                    }
                },
            )
        }
        // El DetailViewModel lee el hex de su SavedStateHandle: la ruta no lleva nada más (AGENTS.md §5).
        composable<DetailRoute> { entry ->
            DetailScreen(
                onBack = {
                    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) navController.popBackStack()
                },
            )
        }
    }
}
