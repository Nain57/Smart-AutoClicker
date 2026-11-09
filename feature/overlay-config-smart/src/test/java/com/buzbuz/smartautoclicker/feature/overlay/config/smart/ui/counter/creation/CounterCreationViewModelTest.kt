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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.creation

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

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
class CounterCreationViewModelTest {

    private val countersFlow = MutableStateFlow<List<Counter>>(emptyList())

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: CounterCreationViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.allEditedCountersFlow } returns countersFlow
        every { mockEditionState.getScenario() } returns SCENARIO
        every { mockEditionState.getCounter(any()) } answers {
            countersFlow.value.find { it.counterName == firstArg<String>() }
        }

        viewModel = CounterCreationViewModel(mockEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has an empty name and a zero starting value`() = runTest {
        collectUiState()

        assertEquals(
            CounterCreationUiState(
                name = "",
                nameError = false,
                startingValue = "0",
                canBeSaved = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `valid name and starting value can be saved`() = runTest {
        collectUiState()

        viewModel.setName(COUNTER_NAME)
        viewModel.setStartingValue("42.5")

        val uiState = viewModel.uiState.value
        assertEquals(COUNTER_NAME, uiState.name)
        assertEquals("42.5", uiState.startingValue)
        assertFalse(uiState.nameError)
        assertTrue(uiState.canBeSaved)
    }

    @Test
    fun `blank name can't be saved`() = runTest {
        collectUiState()

        viewModel.setName("   ")

        assertFalse(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun `already declared name is in error`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_NAME))

        viewModel.setName(COUNTER_NAME)

        assertTrue(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun `name error follows the edited counters`() = runTest {
        collectUiState()
        viewModel.setName(COUNTER_NAME)
        assertFalse(viewModel.uiState.value.nameError)

        countersFlow.value = listOf(counter(COUNTER_NAME))

        assertTrue(viewModel.uiState.value.nameError)
    }

    @Test
    fun `incomplete starting value can't be saved`() = runTest {
        collectUiState()
        viewModel.setName(COUNTER_NAME)

        listOf("", "-", ".", "-.").forEach { value ->
            viewModel.setStartingValue(value)

            assertEquals(value, viewModel.uiState.value.startingValue)
            assertFalse(value, viewModel.uiState.value.canBeSaved)
        }
    }

    @Test
    fun `createCounter adds the counter to the edited scenario`() {
        viewModel.setName(COUNTER_NAME)
        viewModel.setStartingValue("-3.5")

        assertTrue(viewModel.createCounter())

        verify(exactly = 1) {
            mockEditionRepository.addNewCounter(
                Counter(counterName = COUNTER_NAME, defaultValue = -3.5, scenarioId = SCENARIO.id)
            )
        }
    }

    @Test
    fun `created counter name is not in error`() = runTest {
        every { mockEditionRepository.addNewCounter(any()) } answers {
            countersFlow.value += firstArg<Counter>()
        }
        collectUiState()
        viewModel.setName(COUNTER_NAME)

        assertTrue(viewModel.createCounter())

        assertFalse(viewModel.uiState.value.nameError)
    }

    @Test
    fun `createCounter ignores blank name`() {
        viewModel.setName("   ")

        assertFalse(viewModel.createCounter())
        verify(exactly = 0) { mockEditionRepository.addNewCounter(any()) }
    }

    @Test
    fun `createCounter ignores already declared name`() {
        countersFlow.value = listOf(counter(COUNTER_NAME))
        viewModel.setName(COUNTER_NAME)

        assertFalse(viewModel.createCounter())
        verify(exactly = 0) { mockEditionRepository.addNewCounter(any()) }
    }

    @Test
    fun `createCounter ignores incomplete starting value`() {
        viewModel.setName(COUNTER_NAME)
        viewModel.setStartingValue("-")

        assertFalse(viewModel.createCounter())
        verify(exactly = 0) { mockEditionRepository.addNewCounter(any()) }
    }

    @Test
    fun `createCounter does nothing without edited scenario`() {
        every { mockEditionState.getScenario() } returns null
        viewModel.setName(COUNTER_NAME)

        assertFalse(viewModel.createCounter())
        verify(exactly = 0) { mockEditionRepository.addNewCounter(any()) }
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun counter(name: String): Counter =
        Counter(counterName = name, defaultValue = 0.0, scenarioId = SCENARIO.id)

    private companion object {
        const val COUNTER_NAME = "score"
        val SCENARIO = Scenario(Identifier(databaseId = 1L), "Scenario", detectionQuality = 600)
    }
}
