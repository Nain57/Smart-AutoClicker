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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.events

import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetLastReportScenarioUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FilteredEventsSelectorViewModelTest {

    private val mockGetLastReportScenario: GetLastReportScenarioUseCase = mockk()

    private val events = MutableStateFlow<List<Event>?>(null)

    private lateinit var viewModel: FilteredEventsSelectorViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetLastReportScenario.events() } returns events
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading until the events are available`() = runTest {
        every { mockGetLastReportScenario.events() } returns MutableSharedFlow()
        createViewModel(DebugReportTimelineFilter.Events())

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `no items without report`() = runTest {
        createViewModel(DebugReportTimelineFilter.Events())

        assertTrue(currentUiState().items.isEmpty())
    }

    @Test
    fun `all events items with their filtered state`() = runTest {
        events.value = listOf(
            testEvent(id = 1L, name = "First"),
            testEvent(id = 2L, name = "Second"),
            testEvent(id = 3L, name = "Third"),
        )

        createViewModel(DebugReportTimelineFilter.Events(filteredIds = setOf(2L)))

        assertEquals(
            FilteredEventsSelectorUiState(
                items = listOf(
                    FilteredEventsSelectorItem(eventId = 1L, eventName = "First", eventState = true),
                    FilteredEventsSelectorItem(eventId = 2L, eventName = "Second", eventState = false),
                    FilteredEventsSelectorItem(eventId = 3L, eventName = "Third", eventState = true),
                ),
            ),
            currentUiState(),
        )
    }

    @Test
    fun `items are updated with the filtered states`() = runTest {
        events.value = listOf(testEvent(id = 1L, name = "First"), testEvent(id = 2L, name = "Second"))
        createViewModel(DebugReportTimelineFilter.Events(filteredIds = setOf(1L)))

        viewModel.setFilteredState(eventId = 1L, state = true)
        viewModel.setFilteredState(eventId = 2L, state = false)

        assertEquals(
            listOf(
                FilteredEventsSelectorItem(eventId = 1L, eventName = "First", eventState = true),
                FilteredEventsSelectorItem(eventId = 2L, eventName = "Second", eventState = false),
            ),
            currentUiState().items,
        )
    }

    @Test
    fun `filtered states are saved in the filter`() {
        createViewModel(DebugReportTimelineFilter.Events(filteredIds = setOf(1L)))

        viewModel.setFilteredState(eventId = 1L, state = true)
        viewModel.setFilteredState(eventId = 2L, state = false)

        assertEquals(DebugReportTimelineFilter.Events(filteredIds = setOf(2L)), viewModel.getFilter())
    }

    @Test
    fun `saved filter keeps its filter all state`() {
        createViewModel(DebugReportTimelineFilter.Events(filterAll = true))

        viewModel.setFilteredState(eventId = 3L, state = false)

        assertEquals(
            DebugReportTimelineFilter.Events(filterAll = true, filteredIds = setOf(3L)),
            viewModel.getFilter(),
        )
    }

    private fun createViewModel(filter: DebugReportTimelineFilter.Events) {
        viewModel = FilteredEventsSelectorViewModel(
            destination = FilteredEventsSelectorDestination(eventsFilter = filter, onFilterSelected = {}),
            getLastReportScenario = mockGetLastReportScenario,
        )
    }

    private suspend fun currentUiState(): FilteredEventsSelectorUiState =
        viewModel.uiState.filterNotNull().first()
}
