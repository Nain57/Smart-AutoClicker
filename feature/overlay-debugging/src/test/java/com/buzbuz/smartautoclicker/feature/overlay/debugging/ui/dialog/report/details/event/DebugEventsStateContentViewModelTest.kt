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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.event

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllScreenEventStateUseCase
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllTriggerEventStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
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

class DebugEventsStateContentViewModelTest {

    private val mockGetOccurrenceEvent: GetOccurrenceEventUseCase = mockk()
    private val mockGetAllImgEvtState: GetDebugOccurrenceAllScreenEventStateUseCase = mockk()
    private val mockGetAllTrigEvtState: GetDebugOccurrenceAllTriggerEventStateUseCase = mockk()

    private val occurrence = DebugReportEventOccurrence.ScreenEvent(
        eventId = EVENT_ID,
        relativeTimestampMs = 0L,
        conditionsResults = emptyList(),
        counterChanges = emptyList(),
        eventStateChanges = emptyList(),
        frameNumber = 1L,
    )
    private val screenEventsState = MutableStateFlow<List<DebugEventOccurrenceEventState.Screen>>(emptyList())
    private val triggerEventsState = MutableStateFlow<List<DebugEventOccurrenceEventState.Trigger>>(emptyList())

    private lateinit var viewModel: DebugEventsStateContentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns screenEvent()
        every { mockGetAllImgEvtState(occurrence) } returns screenEventsState
        every { mockGetAllTrigEvtState(occurrence) } returns triggerEventsState

        viewModel = DebugEventsStateContentViewModel(
            destination = DebugReportEventOccurrenceDetailsDestination(scenarioId = SCENARIO_ID, occurrence = occurrence),
            getOccurrenceEvent = mockGetOccurrenceEvent,
            getAllImgEvtState = mockGetAllImgEvtState,
            getAllTrigEvtState = mockGetAllTrigEvtState,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading before the events states are read`() {
        assertEquals(DebugEventsStateContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `loading when the event doesn't exist anymore`() = runTest {
        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns null
        screenEventsState.value = listOf(screenState(id = 1L, current = true))
        collectUiState()

        assertEquals(DebugEventsStateContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `empty without events`() = runTest {
        collectUiState()

        assertEquals(DebugEventsStateContentUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `only screen events section without trigger events`() = runTest {
        screenEventsState.value = listOf(
            screenState(id = 1L, current = true),
            screenState(id = 2L, current = false, previous = true),
        )
        collectUiState()

        assertEquals(
            DebugEventsStateContentUiState.Available(
                listOf(
                    imageHeader(),
                    DebugEventStateItem.EventState(key = "image_1", eventName = "Screen 1", isEnabled = true, haveChanged = false),
                    DebugEventStateItem.EventState(key = "image_2", eventName = "Screen 2", isEnabled = false, haveChanged = true),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `screen and trigger events sections with unique keys`() = runTest {
        screenEventsState.value = listOf(screenState(id = 1L, current = true))
        triggerEventsState.value = listOf(
            DebugEventOccurrenceEventState.Trigger(eventId = 1L, eventName = "Trigger 1", currentValue = true, previousValue = false),
        )
        collectUiState()

        assertEquals(
            DebugEventsStateContentUiState.Available(
                listOf(
                    imageHeader(),
                    DebugEventStateItem.EventState(key = "image_1", eventName = "Screen 1", isEnabled = true, haveChanged = false),
                    DebugEventStateItem.Header(title = R.string.item_event_state_header_trigger, icon = R.drawable.ic_trigger_event),
                    DebugEventStateItem.EventState(key = "trigger_1", eventName = "Trigger 1", isEnabled = true, haveChanged = true),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun imageHeader() =
        DebugEventStateItem.Header(title = R.string.item_event_state_header_image, icon = R.drawable.ic_condition)

    private fun screenState(id: Long, current: Boolean, previous: Boolean? = null) =
        DebugEventOccurrenceEventState.Screen(
            eventId = id,
            eventName = "Screen $id",
            currentValue = current,
            previousValue = previous,
            eventPriority = 0,
        )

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
