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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.events

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.GetLastReportScenarioUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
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
        every { mockGetLastReportScenario.screenEvents() } returns screenEvents
        every { mockGetLastReportScenario.triggerEvents() } returns triggerEvents

        viewModel = FilteredEventsSelectorViewModel(mockGetLastReportScenario)
    }

    @Test
    fun `no items before the filter is set`() = runTest {
        screenEvents.value = listOf(screenEvent(1L, "Screen"))

        assertTrue(viewModel.eventsItems.first().isEmpty())
    }

    @Test
    fun `no items without report`() = runTest {
        viewModel.setEventFilter(DebugReportTimelineFilter.Events.Image())

        assertTrue(viewModel.eventsItems.first().isEmpty())
    }

    @Test
    fun `screen events items for an image filter`() = runTest {
        screenEvents.value = listOf(screenEvent(1L, "First"), screenEvent(2L, "Second"))
        triggerEvents.value = listOf(triggerEvent(3L, "Trigger"))

        viewModel.setEventFilter(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(2L)))

        assertEquals(
            listOf(
                FilteredEventsSelectorItem(eventId = 1L, eventName = "First", eventState = true),
                FilteredEventsSelectorItem(eventId = 2L, eventName = "Second", eventState = false),
            ),
            viewModel.eventsItems.first(),
        )
    }

    @Test
    fun `trigger events items for a trigger filter`() = runTest {
        screenEvents.value = listOf(screenEvent(1L, "Screen"))
        triggerEvents.value = listOf(triggerEvent(3L, "Trigger"))

        viewModel.setEventFilter(DebugReportTimelineFilter.Events.Trigger())

        assertEquals(
            listOf(FilteredEventsSelectorItem(eventId = 3L, eventName = "Trigger", eventState = true)),
            viewModel.eventsItems.first(),
        )
    }

    @Test
    fun `filtered states are saved in the filter`() = runTest {
        viewModel.setEventFilter(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(1L)))

        viewModel.setFilteredState(eventId = 1L, state = true)
        viewModel.setFilteredState(eventId = 2L, state = false)

        assertEquals(DebugReportTimelineFilter.Events.Image(filteredIds = setOf(2L)), viewModel.getFilter())
    }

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
