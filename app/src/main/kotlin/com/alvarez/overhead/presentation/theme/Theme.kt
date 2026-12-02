package com.alvarez.overhead.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colores semánticos que Material 3 no tiene como rol (DESIGN.md §Color, «Semánticos»). */
@Immutable
data class OverHeadColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val info: Color,
    val descent: Color,
)

private val lightColors = lightColorScheme(
    primary = red,
    onPrimary = white,
    primaryContainer = redContainer,
    onPrimaryContainer = redOnContainer,
    background = warmBackground,
    onBackground = ink,
    surface = white,
    onSurface = ink,
    surfaceVariant = warmSurfaceVariant,
    onSurfaceVariant = inkSecondary,
    surfaceContainerLowest = white,
    surfaceContainerLow = white,
    surfaceContainer = warmSurfaceVariant,
    outline = radarGrid,
    outlineVariant = borderSoft,
    error = errorRed,
    onError = white,
)

private val semanticColors = OverHeadColors(
    success = successGreen,
    successContainer = successContainerGreen,
    onSuccessContainer = successTextGreen,
    info = infoBlue,
    descent = descentAmber,
)

private val localOverHeadColors = staticCompositionLocalOf { semanticColors }

/**
 * Tema único de la app. **Solo claro** (decisión del desarrollador, DESIGN.md): no depende del modo del
 * sistema ni usa color dinámico. Se aplica una sola vez, en `MainActivity`.
 */
@Composable
fun OverHeadTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(localOverHeadColors provides semanticColors) {
        MaterialTheme(
            colorScheme = lightColors,
            typography = overHeadTypography,
            content = content,
        )
    }
}

/** Acceso a los colores semánticos: `OverHeadTheme.colors.success`. */
object OverHeadTheme {
    val colors: OverHeadColors
        @Composable
        @ReadOnlyComposable
        get() = localOverHeadColors.current
}
