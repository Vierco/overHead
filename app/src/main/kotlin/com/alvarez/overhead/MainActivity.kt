package com.alvarez.overhead

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.alvarez.overhead.presentation.navigation.OverHeadNavHost
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import dagger.hilt.android.AndroidEntryPoint

/** Única Activity: edge-to-edge con iconos de sistema oscuros (solo tema claro, DESIGN.md) y el grafo. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            OverHeadTheme {
                OverHeadNavHost()
            }
        }
    }
}
