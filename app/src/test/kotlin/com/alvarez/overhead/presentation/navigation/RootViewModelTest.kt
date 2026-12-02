package com.alvarez.overhead.presentation.navigation

import com.alvarez.overhead.domain.usecase.IsWelcomeSeenUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val isWelcomeSeen = mockk<IsWelcomeSeenUseCase>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `given the welcome was never seen when starting then it opens the welcome in first launch mode`() = runTest {
        // Given
        coEvery { isWelcomeSeen() } returns false

        // When
        val viewModel = RootViewModel(isWelcomeSeen)
        val beforeLoading = viewModel.startDestination.value
        advanceUntilIdle()

        // Then: sin destino hasta leer DataStore, para no pintar una pantalla y cambiar a otra
        assertNull(beforeLoading)
        assertEquals(AboutRoute(firstLaunch = true), viewModel.startDestination.value)
    }

    @Test
    fun `given the welcome was already seen when starting then it opens the main screen`() = runTest {
        // Given
        coEvery { isWelcomeSeen() } returns true

        // When
        val viewModel = RootViewModel(isWelcomeSeen)
        advanceUntilIdle()

        // Then
        assertEquals(MainRoute, viewModel.startDestination.value)
    }
}
