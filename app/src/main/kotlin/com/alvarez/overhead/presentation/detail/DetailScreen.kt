package com.alvarez.overhead.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Detalle conectado a su ViewModel. Todo lo visual está en [DetailContent], que no tiene estado. */
@Composable
fun DetailScreen(onBack: () -> Unit, viewModel: DetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    DetailContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::onRetry,
        // La URL ya viene validada (https en planespotters.net) desde el mapper (SPEC-0002 RN-6).
        onOpenPhotoPage = { url -> runCatching { uriHandler.openUri(url) } },
    )
}
