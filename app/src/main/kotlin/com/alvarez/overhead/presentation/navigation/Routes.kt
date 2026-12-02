package com.alvarez.overhead.presentation.navigation

import kotlinx.serialization.Serializable

/** Rutas type-safe de Navigation Compose: el compilador comprueba los argumentos. */
@Serializable
data object MainRoute

/**
 * Detalle de un avión. Solo viaja su dirección ICAO (hex): el detalle lee el resto del repositorio
 * (AGENTS.md §5, SPEC-0002 RF-1). Sobrevive a la muerte del proceso vía `SavedStateHandle`.
 */
@Serializable
data class DetailRoute(val hex: String)

/**
 * Bienvenida y «Acerca de» (SPEC-0003). [firstLaunch] decide el botón: «Comenzar» en el primer arranque o
 * «Volver» al abrirla desde el «?» de la pantalla principal.
 */
@Serializable
data class AboutRoute(val firstLaunch: Boolean)
