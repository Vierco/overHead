package com.alvarez.overhead.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** DataStore real sobre un fichero temporal: comprueba lo que de verdad se guarda en disco (SPEC-0003). */
class DataStoreOnboardingRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file: File by lazy { File(folder.root, "test.preferences_pb") }

    private fun TestScope.newDataStore(scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    private fun TestScope.newScope(): CoroutineScope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())

    @Test
    fun `given a fresh install when reading then the welcome is not seen`() = runTest {
        // Given
        val repository = DataStoreOnboardingRepository(newDataStore(backgroundScope))

        // Then
        assertFalse(repository.isWelcomeSeen())
    }

    @Test
    fun `given the welcome was marked when reading then it is seen`() = runTest {
        // Given
        val repository = DataStoreOnboardingRepository(newDataStore(backgroundScope))

        // When
        repository.markWelcomeSeen()

        // Then
        assertTrue(repository.isWelcomeSeen())
    }

    @Test
    fun `given the welcome was marked when the app starts again then it is still seen`() = runTest {
        // Given: una primera instancia guarda y se cierra, como al cerrar la app
        val firstScope = newScope()
        DataStoreOnboardingRepository(newDataStore(firstScope)).markWelcomeSeen()
        firstScope.cancel()
        advanceUntilIdle()

        // When: otra instancia sobre el mismo fichero
        val reopened = DataStoreOnboardingRepository(newDataStore(backgroundScope))

        // Then
        assertTrue(reopened.isWelcomeSeen())
    }

    @Test
    fun `given the store cannot be read when reading then the welcome is shown again`() = runTest {
        // Given
        val broken = mockk<DataStore<Preferences>>()
        every { broken.data } returns flow { throw IOException("disco no disponible") }

        // Then
        assertFalse(DataStoreOnboardingRepository(broken).isWelcomeSeen())
    }
}
