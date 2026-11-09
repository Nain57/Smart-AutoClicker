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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CounterSelectionViewModelTest {

    private val countersFlow = MutableSharedFlow<List<Counter>>(replay = 1)

    private val mockEditionState: IEditionState = mockk()
    private val mockEditionRepository: EditionRepository = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: CounterSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.allEditedCountersFlow } returns countersFlow

        viewModel = CounterSelectionViewModel(
            context = context,
            editionRepository = mockEditionRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while loading`() = runTest {
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `no counters displays an empty list`() = runTest {
        collectUiState()
        countersFlow.emit(emptyList())

        assertTrue(uiState().counters.isEmpty())
    }

    @Test
    fun `counters are sorted by name`() = runTest {
        collectUiState()
        countersFlow.emit(listOf(counter("score"), counter("lives"), counter("bonus")))

        assertEquals(listOf("bonus", "lives", "score"), uiState().counters.map { it.counterName })
    }

    @Test
    fun `counter description displays its starting value`() = runTest {
        collectUiState()
        countersFlow.emit(listOf(counter(COUNTER_A, defaultValue = 1.5)))

        assertEquals(
            CounterSelectionUiItem(
                counterName = COUNTER_A,
                counterStartingValueDesc = context.getString(R.string.field_counter_selection_desc, "1.5"),
            ),
            uiState().counters.single(),
        )
    }

    @Test
    fun `starting value is limited to two fraction digits`() = runTest {
        collectUiState()
        countersFlow.emit(listOf(counter(COUNTER_A, defaultValue = 1.23456)))

        assertEquals(
            context.getString(R.string.field_counter_selection_desc, "1.23"),
            uiState().counters.single().counterStartingValueDesc,
        )
    }

    @Test
    fun `list is updated when a counter is added`() = runTest {
        collectUiState()
        countersFlow.emit(listOf(counter(COUNTER_A)))

        countersFlow.emit(listOf(counter(COUNTER_A), counter(COUNTER_B)))

        assertEquals(listOf(COUNTER_A, COUNTER_B), uiState().counters.map { it.counterName })
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): CounterSelectionUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun counter(name: String, defaultValue: Double = 0.0): Counter =
        Counter(counterName = name, defaultValue = defaultValue, scenarioId = SCENARIO_ID)

    private companion object {
        val SCENARIO_ID = Identifier(databaseId = 1L)
        const val COUNTER_A = "counterA"
        const val COUNTER_B = "counterB"
    }
}
