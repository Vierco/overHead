package com.alvarez.overhead.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Persistencia local (SPEC-0003). Una sola instancia de DataStore por fichero, como exige la librería. */
@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    private const val PREFERENCES_FILE = "overhead_prefs"

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile(PREFERENCES_FILE) })
}
