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

import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventGroupState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllEventStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEventOccurrence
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
    private val mockGetAllEventState: GetDebugOccurrenceAllEventStateUseCase = mockk()

    private val occurrence = testEventOccurrence(eventId = EVENT_ID)
    private val eventsState = MutableStateFlow<List<DebugEventOccurrenceEventGroupState>>(emptyList())

    private lateinit var viewModel: DebugEventsStateContentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns testEvent(id = EVENT_ID)
        every { mockGetAllEventState(occurrence) } returns eventsState

        viewModel = DebugEventsStateContentViewModel(
            destination = DebugReportEventOccurrenceDetailsDestination(scenarioId = SCENARIO_ID, occurrence = occurrence),
            getOccurrenceEvent = mockGetOccurrenceEvent,
            getAllEventState = mockGetAllEventState,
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
        eventsState.value = listOf(groupState(id = 1L, current = true, eventState(id = 1L, current = true)))
        collectUiState()

        assertEquals(DebugEventsStateContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `empty without events`() = runTest {
        collectUiState()

        assertEquals(DebugEventsStateContentUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `groups with their events, keeping the use case order`() = runTest {
        eventsState.value = listOf(
            groupState(
                id = 20L,
                current = true,
                eventState(id = 2L, current = true),
                eventState(id = 1L, current = false, previous = true),
            ),
            groupState(id = 10L, current = false, eventState(id = 3L, current = true), previous = true),
        )
        collectUiState()

        assertEquals(
            DebugEventsStateContentUiState.Available(
                listOf(
                    DebugEventGroupStateItem(
                        groupId = 20L,
                        groupName = "Group 20",
                        isEnabled = true,
                        haveChanged = false,
                        isExpanded = true,
                        events = listOf(
                            DebugEventStateItem(eventId = 2L, eventName = "Event 2", isEnabled = true, haveChanged = false),
                            DebugEventStateItem(eventId = 1L, eventName = "Event 1", isEnabled = false, haveChanged = true),
                        ),
                    ),
                    DebugEventGroupStateItem(
                        groupId = 10L,
                        groupName = "Group 10",
                        isEnabled = false,
                        haveChanged = true,
                        isExpanded = false,
                        events = listOf(
                            DebugEventStateItem(eventId = 3L, eventName = "Event 3", isEnabled = true, haveChanged = false),
                        ),
                    ),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `single group is expanded by default`() = runTest {
        eventsState.value = listOf(groupState(id = 10L, current = true, eventState(id = 1L, current = true)))
        collectUiState()

        assertEquals(true, viewModel.uiState.value.groups().single().isExpanded)
    }

    @Test
    fun `user expanded state overrides the default`() = runTest {
        eventsState.value = listOf(
            groupState(id = 10L, current = true, eventState(id = 1L, current = false, previous = true)),
            groupState(id = 20L, current = true, eventState(id = 2L, current = true)),
        )
        collectUiState()

        viewModel.setGroupExpanded(10L, false)
        viewModel.setGroupExpanded(20L, true)

        assertEquals(listOf(false, true), viewModel.uiState.value.groups().map { it.isExpanded })
    }

    private fun DebugEventsStateContentUiState.groups(): List<DebugEventGroupStateItem> =
        (this as DebugEventsStateContentUiState.Available).groupsState

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun groupState(
        id: Long,
        current: Boolean,
        vararg events: DebugEventOccurrenceEventState,
        previous: Boolean? = null,
    ) =
        DebugEventOccurrenceEventGroupState(
            groupId = id,
            groupName = "Group $id",
            currentValue = current,
            previousValue = previous,
            events = events.toList(),
        )

    private fun eventState(id: Long, current: Boolean, previous: Boolean? = null) =
        DebugEventOccurrenceEventState(
            eventId = id,
            eventName = "Event $id",
            currentValue = current,
            previousValue = previous,
        )
}

private const val SCENARIO_ID = 10L
private const val EVENT_ID = 1L
