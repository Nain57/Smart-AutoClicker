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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetLastReportScenarioUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testHeldEventCheck
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DebugReportTimelineViewModelTest {

    private val mockDebuggingRepository: DebuggingRepository = mockk()
    private val mockGetLastReportScenario: GetLastReportScenarioUseCase = mockk()

    private val occurrences = MutableStateFlow<List<DebugReportEventOccurrence>?>(null)
    private val scenario = MutableStateFlow<Scenario?>(null)
    private val events = MutableStateFlow<List<Event>?>(null)

    private lateinit var context: Context
    private lateinit var viewModel: DebugReportTimelineViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockDebuggingRepository.getLastReportEventsOccurrences() } returns occurrences
        every { mockGetLastReportScenario.scenario() } returns scenario
        every { mockGetLastReportScenario.events() } returns events

        viewModel = DebugReportTimelineViewModel(context, mockDebuggingRepository, mockGetLastReportScenario)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading before the report is read`() {
        assertEquals(DebugReportTimelineUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `not available without report`() = runTest {
        collectUiState()

        assertEquals(DebugReportTimelineUiState.NotAvailable, viewModel.uiState.value)
    }

    @Test
    fun `not available when the report scenario doesn't exist anymore`() = runTest {
        occurrences.value = listOf(occurrence())
        collectUiState()

        assertEquals(DebugReportTimelineUiState.NotAvailable, viewModel.uiState.value)
    }

    @Test
    fun `empty without occurrences`() = runTest {
        setReport(occurrences = emptyList())
        collectUiState()

        assertEquals(DebugReportTimelineUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `event occurrence`() = runTest {
        setReport(
            occurrences = listOf(occurrence(timestampMs = 1_500, frameNumber = 42)),
            events = listOf(
                testEvent(id = EVENT_ID, name = EVENT_NAME, actions = listOf(mockk<Click>(), mockk<Pause>())),
            ),
        )
        collectUiState()

        val state = viewModel.uiState.value as DebugReportTimelineUiState.Available
        assertEquals(1_500L, state.durationMs)

        val item = state.eventsOccurrences.single()
        assertEquals(EVENT_NAME, item.eventName)
        assertEquals(SCENARIO_ID, item.scenarioId)
        assertEquals(R.drawable.ic_screen_event, item.eventNameIconRes)
        assertEquals(DebugReportTimelineOccurrenceKind.EVENT, item.kind)
        assertTrue(item.hasDetails)
        assertEquals(context.getString(R.string.item_event_occurrence_frame_number, 42L), item.occurrenceText)
        assertEquals(
            listOf(
                DebugReportTimelineEventActionItem(id = 0, iconRes = R.drawable.ic_action_click),
                DebugReportTimelineEventActionItem(id = 1, iconRes = R.drawable.ic_action_pause),
            ),
            item.actions,
        )
    }

    @Test
    fun `held event checks`() = runTest {
        setReport(
            occurrences = listOf(
                heldCheck(releaseReason = null),
                heldCheck(releaseReason = DebugReportHoldReleaseReason.UNFULFILLED),
                heldCheck(releaseReason = DebugReportHoldReleaseReason.ACTIONS_COMPLETED),
            ),
            events = listOf(testEvent(id = EVENT_ID, actions = listOf(mockk<Click>()))),
        )
        collectUiState()

        val (held, unfulfilled, completed) =
            (viewModel.uiState.value as DebugReportTimelineUiState.Available).eventsOccurrences

        assertEquals(DebugReportTimelineOccurrenceKind.HOLD, held.kind)
        assertTrue(held.hasDetails)
        assertTrue(held.actions.isEmpty())
        assertEquals(R.drawable.ic_hold_touch, held.eventNameIconRes)

        assertEquals(DebugReportTimelineOccurrenceKind.RELEASE, unfulfilled.kind)
        assertTrue(unfulfilled.hasDetails)

        assertEquals(DebugReportTimelineOccurrenceKind.RELEASE, completed.kind)
        assertFalse(completed.hasDetails)
    }

    @Test
    fun `occurrences of deleted events are not displayed`() = runTest {
        setReport(
            occurrences = listOf(occurrence(eventId = 99L), occurrence()),
            events = listOf(testEvent(id = EVENT_ID)),
        )
        collectUiState()

        val items = (viewModel.uiState.value as DebugReportTimelineUiState.Available).eventsOccurrences
        assertEquals(listOf(1), items.map { it.id })
    }

    @Test
    fun `filters are applied`() = runTest {
        setReport(
            occurrences = listOf(occurrence(eventId = EVENT_ID), occurrence(eventId = OTHER_EVENT_ID)),
            events = listOf(testEvent(id = EVENT_ID, name = EVENT_NAME), testEvent(id = OTHER_EVENT_ID, name = "Other")),
        )
        collectUiState()

        val filters = listOf(DebugReportTimelineFilter.Events(filteredIds = setOf(OTHER_EVENT_ID)))
        viewModel.setFilters(filters)

        assertEquals(filters, viewModel.getFilters())
        val items = (viewModel.uiState.value as DebugReportTimelineUiState.Available).eventsOccurrences
        assertEquals(listOf(EVENT_NAME), items.map { it.eventName })
    }

    @Test
    fun `report duration is 0 when not available`() = runTest {
        collectUiState()

        assertEquals(0L, viewModel.getReportDurationMs())
    }

    @Test
    fun `report duration is the timestamp of the last occurrence`() = runTest {
        setReport(
            occurrences = listOf(occurrence(timestampMs = 100), occurrence(timestampMs = 2_500)),
            events = listOf(testEvent(id = EVENT_ID)),
        )
        collectUiState()

        assertEquals(2_500L, viewModel.getReportDurationMs())
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun setReport(occurrences: List<DebugReportEventOccurrence>, events: List<Event> = emptyList()) {
        this.occurrences.value = occurrences
        this.scenario.value = Scenario(id = Identifier(id = SCENARIO_ID), name = "Scenario", detectionQuality = 600)
        this.events.value = events
    }

    private fun occurrence(eventId: Long = EVENT_ID, timestampMs: Long = 0, frameNumber: Long = 1) =
        testEventOccurrence(eventId = eventId, relativeTimestampMs = timestampMs, frameNumber = frameNumber)

    private fun heldCheck(releaseReason: DebugReportHoldReleaseReason?) =
        testHeldEventCheck(eventId = EVENT_ID, releaseReason = releaseReason, holdDurationMs = 1_000)
}

private const val SCENARIO_ID = 1L
private const val EVENT_ID = 10L
private const val EVENT_NAME = "Event"
private const val OTHER_EVENT_ID = 20L
