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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetLastReportScenarioUseCase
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

    private val screenEvents = MutableStateFlow<List<ScreenEvent>?>(null)
    private val triggerEvents = MutableStateFlow<List<TriggerEvent>?>(null)

    private lateinit var viewModel: FilteredEventsSelectorViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetLastReportScenario.screenEvents() } returns screenEvents
        every { mockGetLastReportScenario.triggerEvents() } returns triggerEvents
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading until the events are available`() = runTest {
        every { mockGetLastReportScenario.screenEvents() } returns MutableSharedFlow()
        createViewModel(DebugReportTimelineFilter.Events.Image())

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `no items without report`() = runTest {
        createViewModel(DebugReportTimelineFilter.Events.Image())

        assertTrue(currentUiState().items.isEmpty())
    }

    @Test
    fun `screen events items for an image filter`() = runTest {
        screenEvents.value = listOf(screenEvent(1L, "First"), screenEvent(2L, "Second"))
        triggerEvents.value = listOf(triggerEvent(3L, "Trigger"))

        createViewModel(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(2L)))

        assertEquals(
            FilteredEventsSelectorUiState(
                title = R.string.field_debug_filter_image_events_title,
                items = listOf(
                    FilteredEventsSelectorItem(eventId = 1L, eventName = "First", eventState = true),
                    FilteredEventsSelectorItem(eventId = 2L, eventName = "Second", eventState = false),
                ),
            ),
            currentUiState(),
        )
    }

    @Test
    fun `trigger events items for a trigger filter`() = runTest {
        screenEvents.value = listOf(screenEvent(1L, "Screen"))
        triggerEvents.value = listOf(triggerEvent(3L, "Trigger"))

        createViewModel(DebugReportTimelineFilter.Events.Trigger())

        assertEquals(
            FilteredEventsSelectorUiState(
                title = R.string.field_debug_filter_trigger_events_title,
                items = listOf(FilteredEventsSelectorItem(eventId = 3L, eventName = "Trigger", eventState = true)),
            ),
            currentUiState(),
        )
    }

    @Test
    fun `items are updated with the filtered states`() = runTest {
        screenEvents.value = listOf(screenEvent(1L, "First"), screenEvent(2L, "Second"))
        createViewModel(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(1L)))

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
        createViewModel(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(1L)))

        viewModel.setFilteredState(eventId = 1L, state = true)
        viewModel.setFilteredState(eventId = 2L, state = false)

        assertEquals(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(2L)), viewModel.getFilter())
    }

    @Test
    fun `saved filter keeps its type and filter all state`() {
        createViewModel(DebugReportTimelineFilter.Events.Trigger(filterAll = true))

        viewModel.setFilteredState(eventId = 3L, state = false)

        assertEquals(
            DebugReportTimelineFilter.Events.Trigger(filterAll = true, filteredIds = setOf(3L)),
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

    private fun screenEvent(id: Long, name: String) = ScreenEvent(
        id = Identifier(id = id),
        scenarioId = Identifier(id = 1L),
        name = name,
        conditionOperator = 1,
        priority = 0,
        keepDetecting = false,
        cooldownMs = 0,
    )

    private fun triggerEvent(id: Long, name: String) = TriggerEvent(
        id = Identifier(id = id),
        scenarioId = Identifier(id = 1L),
        name = name,
        conditionOperator = 1,
    )
}
