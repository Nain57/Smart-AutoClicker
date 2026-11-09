/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy

import android.app.Application
import android.os.Build

import androidx.lifecycle.SavedStateHandle
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.CopyScenarioUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], application = Application::class)
class ScenarioCopyViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockCopyScenarioUseCase: CopyScenarioUseCase = mockk()

    private lateinit var viewModel: ScenarioCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { mockCopyScenarioUseCase(any(), any(), any()) } returns true
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state uses the default name`() {
        createViewModel()

        val state = viewModel.uiState.value
        assertEquals(DEFAULT_NAME, state.name)
        assertFalse(state.nameError)
        assertTrue(state.canBeSaved)
        assertFalse(state.isCopied)
    }

    @Test
    fun `setName updates the name`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setName("My copy")

        assertEquals("My copy", viewModel.uiState.value.name)
    }

    @Test
    fun `empty name is in error and can't be saved`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setName("")

        val state = viewModel.uiState.value
        assertTrue(state.nameError)
        assertFalse(state.canBeSaved)
    }

    @Test
    fun `copyScenario copies the scenario of the route with the selected name`() = runTest {
        createViewModel(isSmart = true)
        collectUiState()
        viewModel.setName("My copy")

        viewModel.copyScenario()

        coVerify(exactly = 1) { mockCopyScenarioUseCase(SCENARIO_ID, true, "My copy") }
        val state = viewModel.uiState.value
        assertTrue(state.isCopied)
        assertFalse(state.canBeSaved)
    }

    @Test
    fun `copyScenario copies a dumb scenario`() = runTest {
        createViewModel(isSmart = false)
        collectUiState()

        viewModel.copyScenario()

        coVerify(exactly = 1) { mockCopyScenarioUseCase(SCENARIO_ID, false, DEFAULT_NAME) }
    }

    @Test
    fun `copyScenario with an empty name does nothing`() = runTest {
        createViewModel()
        collectUiState()
        viewModel.setName("")

        viewModel.copyScenario()

        coVerify(exactly = 0) { mockCopyScenarioUseCase(any(), any(), any()) }
        assertFalse(viewModel.uiState.value.isCopied)
    }

    @Test
    fun `dialog is closed even if the copy has failed`() = runTest {
        coEvery { mockCopyScenarioUseCase(any(), any(), any()) } returns false
        createViewModel()
        collectUiState()

        viewModel.copyScenario()

        assertTrue(viewModel.uiState.value.isCopied)
    }

    @Test
    fun `scenario can't be copied twice while it is copied`() = runTest {
        val copy = CompletableDeferred<Boolean>()
        coEvery { mockCopyScenarioUseCase(any(), any(), any()) } coAnswers { copy.await() }
        createViewModel()
        collectUiState()

        viewModel.copyScenario()
        val copyingState = viewModel.uiState.value
        viewModel.copyScenario()

        assertFalse(copyingState.canBeSaved)
        assertFalse(copyingState.isCopied)
        coVerify(exactly = 1) { mockCopyScenarioUseCase(any(), any(), any()) }

        copy.complete(true)
        assertTrue(viewModel.uiState.value.isCopied)
    }

    private fun createViewModel(isSmart: Boolean = true) {
        viewModel = ScenarioCopyViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(
                    "scenarioId" to SCENARIO_ID,
                    "isSmart" to isSmart,
                    "defaultName" to DEFAULT_NAME,
                )
            ),
            copyScenarioUseCase = mockCopyScenarioUseCase,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }
}

private const val SCENARIO_ID = 42L
private const val DEFAULT_NAME = "Scenario name"
