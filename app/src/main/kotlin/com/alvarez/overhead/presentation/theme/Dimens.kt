package com.alvarez.overhead.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing de DESIGN.md (múltiplos de 4 dp). */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

/** Radios de DESIGN.md. */
object Radius {
    val small = RoundedCornerShape(8.dp)
    val medium = RoundedCornerShape(16.dp)
    val large = RoundedCornerShape(20.dp)
    val full = RoundedCornerShape(percent = 50)
}

/** Medidas fijas de componentes (DESIGN.md §Componentes y §Reglas mobile). */
object Sizes {
    val minTouchTarget = 48.dp
    val radarHeight = 310.dp
    val cardTypeBoxWidth = 80.dp
    val cardTypeBoxHeight = 76.dp
    val iconSmall = 16.dp
    val icon = 24.dp
    val border = 1.dp
    val borderHighlighted = 1.5.dp
}
