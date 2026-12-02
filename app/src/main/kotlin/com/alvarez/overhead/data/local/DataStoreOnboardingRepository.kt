package com.alvarez.overhead.data.local

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.alvarez.overhead.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.first
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * «Bienvenida vista» en DataStore Preferences (SPEC-0003). Es un único booleano no sensible en el
 * almacenamiento privado de la app (SECURITY_MOBILE.md §Persistencia).
 */
@Singleton
class DataStoreOnboardingRepository @Inject constructor(private val dataStore: DataStore<Preferences>) :
    OnboardingRepository {
    override suspend fun isWelcomeSeen(): Boolean = try {
        dataStore.data.first()[WELCOME_SEEN] ?: false
    } catch (e: IOException) {
        // No se puede leer: se trata como «no vista» y la bienvenida vuelve a salir (SPEC-0003 RN-3).
        Log.w(TAG, "No se pudo leer DataStore: ${e::class.simpleName}")
        false
    }

    override suspend fun markWelcomeSeen() {
        try {
            dataStore.edit { it[WELCOME_SEEN] = true }
        } catch (e: IOException) {
            // Sin consecuencias: la bienvenida volverá a salir la próxima vez (SPEC-0003 §Errores).
            Log.w(TAG, "No se pudo guardar en DataStore: ${e::class.simpleName}")
        }
    }

    private companion object {
        const val TAG = "OnboardingRepository"
        val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")
    }
}
