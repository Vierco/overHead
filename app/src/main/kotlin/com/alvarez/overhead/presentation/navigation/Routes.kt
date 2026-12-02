package com.alvarez.overhead.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
data object MainRoute

@Serializable
data class DetailRoute(val hex: String)

@Serializable
data class AboutRoute(val firstLaunch: Boolean)
