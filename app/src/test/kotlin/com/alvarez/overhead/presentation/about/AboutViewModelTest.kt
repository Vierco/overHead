package com.alvarez.overhead.presentation.about

import androidx.lifecycle.SavedStateHandle
import com.alvarez.overhead.domain.usecase.MarkWelcomeSeenUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val markWelcomeSeen = mockk<MarkWelcomeSeenUseCase>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { markWelcomeSeen() } coAnswers { delay(100) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(firstLaunch: Boolean?): AboutViewModel {
        val arguments = listOfNotNull(firstLaunch?.let { AboutViewModel.FIRST_LAUNCH_ARG to it }).toMap()
        return AboutViewModel(savedStateHandle = SavedStateHandle(arguments), markWelcomeSeen = markWelcomeSeen)
    }

    @Test
    fun `given the first launch when starting then it stores the welcome before letting the ui navigate`() = runTest {
        // Given
        val viewModel = viewModel(firstLaunch = true)

        // When
        viewModel.onStart()
        runCurrent()

        // Then: mientras se guarda, todavía no se navega
        assertFalse(viewModel.uiState.value.started)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.started)
        coVerify(exactly = 1) { markWelcomeSeen() }
    }

    @Test
    fun `given a double tap on start when starting then it stores only once`() = runTest {
        // Given
        val viewModel = viewModel(firstLaunch = true)

        // When
        viewModel.onStart()
        viewModel.onStart()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { markWelcomeSeen() }
    }

    @Test
    fun `given it was opened from the help button when starting then nothing is stored`() = runTest {
        // Given
        val viewModel = viewModel(firstLaunch = false)

        // When
        viewModel.onStart()
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.firstLaunch)
        assertFalse(viewModel.uiState.value.started)
        coVerify(exactly = 0) { markWelcomeSeen() }
    }

    @Test
    fun `given no mode in the saved state when opened then it behaves as opened from the help button`() = runTest {
        assertFalse(viewModel(firstLaunch = null).uiState.value.firstLaunch)
    }
}
