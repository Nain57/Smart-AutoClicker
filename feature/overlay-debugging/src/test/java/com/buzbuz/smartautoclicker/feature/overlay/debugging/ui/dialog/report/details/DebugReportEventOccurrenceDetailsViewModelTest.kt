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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details

import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testHeldEventCheck

import io.mockk.coEvery
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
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

class DebugReportEventOccurrenceDetailsViewModelTest {

    private val mockGetOccurrenceEvent: GetOccurrenceEventUseCase = mockk()

    private lateinit var viewModel: DebugReportEventOccurrenceDetailsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `empty title while the event is loading`() {
        createViewModel(testEventOccurrence(eventId = EVENT_ID))

        assertEquals(
            DebugReportEventOccurrenceUiState(dialogTitle = "", pages = DebugReportEventOccurrencePage.entries),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `event name as title with all pages for an event occurrence`() = runTest {
        val occurrence = testEventOccurrence(eventId = EVENT_ID)
        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns testEvent(id = EVENT_ID, name = "Collect reward")
        createViewModel(occurrence)
        collectUiState()

        assertEquals(
            DebugReportEventOccurrenceUiState(
                dialogTitle = "Collect reward",
                pages = listOf(
                    DebugReportEventOccurrencePage.CONDITIONS,
                    DebugReportEventOccurrencePage.EVENTS_STATE,
                    DebugReportEventOccurrencePage.COUNTERS,
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `only the conditions page for a held event check`() = runTest {
        val occurrence = testHeldEventCheck(eventId = EVENT_ID, releaseReason = DebugReportHoldReleaseReason.UNFULFILLED)
        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns testEvent(id = EVENT_ID, name = "Hold jump")
        createViewModel(occurrence)
        collectUiState()

        assertEquals(
            DebugReportEventOccurrenceUiState(
                dialogTitle = "Hold jump",
                pages = listOf(DebugReportEventOccurrencePage.CONDITIONS),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `empty title when the event doesn't exist anymore`() = runTest {
        val occurrence = testEventOccurrence(eventId = EVENT_ID)
        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns null
        createViewModel(occurrence)
        collectUiState()

        assertEquals("", viewModel.uiState.value.dialogTitle)
    }

    private fun createViewModel(occurrence: DebugReportEventOccurrence) {
        viewModel = DebugReportEventOccurrenceDetailsViewModel(
            destination = DebugReportEventOccurrenceDetailsDestination(scenarioId = SCENARIO_ID, occurrence = occurrence),
            getOccurrenceEvent = mockGetOccurrenceEvent,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}

private const val SCENARIO_ID = 10L
private const val EVENT_ID = 1L
