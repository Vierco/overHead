package com.alvarez.overhead.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.alvarez.overhead.R
import com.alvarez.overhead.presentation.theme.Spacing

/**
 * Detalle **provisional** de la primera entrega de la Fase 4: solo comprueba que la navegación lleva el
 * hex. Se sustituye por `DetailScreen` (SPEC-0002) en la segunda entrega.
 */
@Composable
fun DetailPlaceholderScreen(hex: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        TextButton(onClick = onBack) {
            Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = null)
            Text(text = stringResource(R.string.detail_back))
        }
        Text(
            text = stringResource(R.string.detail_placeholder, hex),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
