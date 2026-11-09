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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.counter

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceCounterState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllCounterStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DebugCounterStateContentViewModelTest {

    private val mockGetOccurrenceEvent: GetOccurrenceEventUseCase = mockk()
    private val mockGetAllCounterState: GetDebugOccurrenceAllCounterStateUseCase = mockk()

    private val occurrence = DebugReportEventOccurrence.ScreenEvent(
        eventId = EVENT_ID,
        relativeTimestampMs = 0L,
        conditionsResults = emptyList(),
        counterChanges = emptyList(),
        eventStateChanges = emptyList(),
        frameNumber = 1L,
    )
    private val countersState = MutableStateFlow<List<DebugEventOccurrenceCounterState>>(emptyList())

    private lateinit var context: Context
    private lateinit var viewModel: DebugCounterStateContentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns screenEvent()
        every { mockGetAllCounterState(occurrence) } returns countersState

        viewModel = DebugCounterStateContentViewModel(
            context = context,
            destination = DebugReportEventOccurrenceDetailsDestination(scenarioId = SCENARIO_ID, occurrence = occurrence),
            getOccurrenceEvent = mockGetOccurrenceEvent,
            getAllCounterState = mockGetAllCounterState,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading before the counters are read`() {
        assertEquals(DebugCounterStateContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `loading when the event doesn't exist anymore`() = runTest {
        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns null
        countersState.value = listOf(DebugEventOccurrenceCounterState(counterName = "Level", currentValue = 1.0))
        collectUiState()

        assertEquals(DebugCounterStateContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `empty without counters`() = runTest {
        collectUiState()

        assertEquals(DebugCounterStateContentUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `counters values with the previous value when changed`() = runTest {
        countersState.value = listOf(
            DebugEventOccurrenceCounterState(counterName = "Level", currentValue = 12.0),
            DebugEventOccurrenceCounterState(counterName = "Rewards", currentValue = 126.5, previousValue = 125.0),
        )
        collectUiState()

        assertEquals(
            DebugCounterStateContentUiState.Available(
                listOf(
                    CounterStateItem(counterName = "Level", valueText = "12"),
                    CounterStateItem(counterName = "Rewards", valueText = "125 » 126.5"),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `counters values are updated`() = runTest {
        collectUiState()

        countersState.value = listOf(DebugEventOccurrenceCounterState(counterName = "Level", currentValue = 2.0))

        assertEquals(
            DebugCounterStateContentUiState.Available(listOf(CounterStateItem(counterName = "Level", valueText = "2"))),
            viewModel.uiState.value,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun screenEvent() = ScreenEvent(
        id = Identifier(id = EVENT_ID),
        scenarioId = Identifier(id = SCENARIO_ID),
        name = "Screen event",
        conditionOperator = 1,
        priority = 0,
        keepDetecting = false,
        cooldownMs = 0,
    )
}

private const val SCENARIO_ID = 10L
private const val EVENT_ID = 1L
