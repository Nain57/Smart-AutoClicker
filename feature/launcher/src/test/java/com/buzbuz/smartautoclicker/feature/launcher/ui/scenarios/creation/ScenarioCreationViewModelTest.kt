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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation

import android.content.Context

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.CreateScenarioUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioCreationViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val userBillingStateFlow = MutableStateFlow(UserBillingState.AD_REQUESTED)

    private val mockContext: Context = mockk()
    private val mockRevenueRepository: IRevenueRepository = mockk()
    private val mockCreateScenarioUseCase: CreateScenarioUseCase = mockk()

    private lateinit var viewModel: ScenarioCreationViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { mockContext.getString(R.string.default_scenario_name) } returns DEFAULT_NAME
        every { mockRevenueRepository.userBillingState } returns userBillingStateFlow
        coEvery { mockCreateScenarioUseCase(any(), any(), any()) } just runs

        viewModel = ScenarioCreationViewModel(mockContext, mockRevenueRepository, mockCreateScenarioUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is a smart scenario with the default name`() {
        val state = viewModel.uiState.value

        assertEquals(DEFAULT_NAME, state.name)
        assertFalse(state.nameError)
        assertEquals(ScenarioType.SMART, state.selectedType)
        assertTrue(state.canBeSaved)
        assertFalse(state.isCreated)
    }

    @Test
    fun `paid limitation warning is shown when pro mode is not purchased`() = runTest {
        collectUiState()

        assertTrue(viewModel.uiState.value.showPaidLimitationWarning)
    }

    @Test
    fun `paid limitation warning is hidden when pro mode is purchased`() = runTest {
        collectUiState()
        userBillingStateFlow.value = UserBillingState.PURCHASED

        assertFalse(viewModel.uiState.value.showPaidLimitationWarning)
    }

    @Test
    fun `setName updates the name`() = runTest {
        collectUiState()
        viewModel.setName("My scenario")

        assertEquals("My scenario", viewModel.uiState.value.name)
    }

    @Test
    fun `empty name is in error and can't be saved`() = runTest {
        collectUiState()
        viewModel.setName("")

        val state = viewModel.uiState.value
        assertTrue(state.nameError)
        assertFalse(state.canBeSaved)
    }

    @Test
    fun `setSelectedType updates the selected type`() = runTest {
        collectUiState()
        viewModel.setSelectedType(ScenarioType.DUMB)

        assertEquals(ScenarioType.DUMB, viewModel.uiState.value.selectedType)
    }

    @Test
    fun `createScenario creates the scenario with the selected values`() = runTest {
        collectUiState()
        viewModel.setName("My scenario")
        viewModel.setSelectedType(ScenarioType.DUMB)

        viewModel.createScenario()

        coVerify(exactly = 1) { mockCreateScenarioUseCase(mockContext, "My scenario", ScenarioType.DUMB) }
        val state = viewModel.uiState.value
        assertTrue(state.isCreated)
        assertFalse(state.canBeSaved)
    }

    @Test
    fun `createScenario with an empty name does nothing`() = runTest {
        collectUiState()
        viewModel.setName("")

        viewModel.createScenario()

        coVerify(exactly = 0) { mockCreateScenarioUseCase(any(), any(), any()) }
        assertFalse(viewModel.uiState.value.isCreated)
    }

    @Test
    fun `scenario can't be saved twice while it is created`() = runTest {
        val creation = CompletableDeferred<Unit>()
        coEvery { mockCreateScenarioUseCase(any(), any(), any()) } coAnswers { creation.await() }
        collectUiState()

        viewModel.createScenario()
        val creatingState = viewModel.uiState.value
        viewModel.createScenario()

        assertFalse(creatingState.canBeSaved)
        assertFalse(creatingState.isCreated)
        coVerify(exactly = 1) { mockCreateScenarioUseCase(any(), any(), any()) }

        creation.complete(Unit)
        assertTrue(viewModel.uiState.value.isCreated)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }
}

private const val DEFAULT_NAME = "Default name"
