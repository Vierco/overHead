package com.alvarez.overhead.presentation.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Pantalla principal conectada a su ViewModel. Solo hace lo que es de Android: comprobar y pedir el permiso
 * de ubicación y abrir los ajustes. Todo lo demás lo pinta [MainContent], que no tiene estado.
 */
@Composable
fun MainScreen(
    onFlightClick: (hex: String) -> Unit,
    onAboutClick: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Sin justificación tras una denegación = «no volver a preguntar»: solo queda abrir los ajustes.
        val permanentlyDenied = !granted &&
            activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, LOCATION_PERMISSION)
        viewModel.onPermissionResult(granted = granted, permanentlyDenied = permanentlyDenied)
    }

    // Al volver a la app (por ejemplo, desde los ajustes) se comprueba de nuevo el permiso.
    LifecycleResumeEffect(Unit) {
        viewModel.onPermissionChecked(granted = context.hasLocationPermission())
        onPauseOrDispose { }
    }

    MainContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::onSearch,
        onRetrySearch = viewModel::onRetrySearch,
        onBackToRadar = viewModel::onBackToRadar,
        onRefresh = viewModel::onRefresh,
        onRequestPermission = { permissionLauncher.launch(LOCATION_PERMISSION) },
        onOpenSettings = { context.openAppSettings() },
        onFlightClick = onFlightClick,
        onAboutClick = onAboutClick,
    )
}

private const val LOCATION_PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

private fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, LOCATION_PERMISSION) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
