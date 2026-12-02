package com.alvarez.overhead.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.LocationError
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.repository.LocationRepository
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/**
 * Ubicación aproximada con Fused Location Provider (ADR-0007).
 *
 * - Solo `ACCESS_COARSE_LOCATION` y una única posición por refresco: no hay seguimiento continuo.
 * - Cancelable: `await(cancellationTokenSource)` cancela la petición al proveedor si se cancela la
 *   corrutina, que es lo que hace `flatMapLatest` con un refresco nuevo (ADR-0005).
 * - Si no hay posición en [CURRENT_LOCATION_TIMEOUT], se usa la última conocida.
 * - Nunca registra la ubicación en los logs (SECURITY_MOBILE.md).
 */
class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: FusedLocationProviderClient,
) : LocationRepository {
    override suspend fun currentLocation(): Result<GeoPoint, LocationError> {
        if (!hasPermission()) return Result.Failure(LocationError.PermissionMissing)
        if (!isLocationEnabled()) return Result.Failure(LocationError.Disabled)
        return try {
            val location = withTimeoutOrNull(CURRENT_LOCATION_TIMEOUT) { currentFix() } ?: lastKnown()
            location?.let { Result.Success(GeoPoint(it.latitude, it.longitude)) }
                ?: Result.Failure(LocationError.Unavailable)
        } catch (e: SecurityException) {
            // El permiso se revocó entre la comprobación y la petición.
            Result.Failure(LocationError.PermissionMissing)
        }
    }

    // await(CancellationTokenSource) de kotlinx-coroutines-play-services es experimental, pero es la pieza que
    // cancela la petición al proveedor cuando se cancela la corrutina (ADR-0005, ADR-0007).
    @OptIn(ExperimentalCoroutinesApi::class)
    @SuppressLint("MissingPermission") // Se comprueba en currentLocation().
    private suspend fun currentFix(): Location? {
        val cancellation = CancellationTokenSource()
        return try {
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                .await(cancellation)
        } catch (e: ApiException) {
            null
        }
    }

    @SuppressLint("MissingPermission") // Se comprueba en currentLocation().
    private suspend fun lastKnown(): Location? = try {
        client.lastLocation.await()
    } catch (e: ApiException) {
        null
    }

    private fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    private fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    private companion object {
        val CURRENT_LOCATION_TIMEOUT = 10.seconds
    }
}
