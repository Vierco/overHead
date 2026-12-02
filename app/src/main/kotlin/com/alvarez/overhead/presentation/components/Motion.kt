package com.alvarez.overhead.presentation.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * `false` si el usuario ha quitado las animaciones del sistema (Opciones de desarrollador o Accesibilidad).
 * Las animaciones decorativas (barrido del radar, brillo del skeleton) se desactivan entonces (DESIGN.md).
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}
