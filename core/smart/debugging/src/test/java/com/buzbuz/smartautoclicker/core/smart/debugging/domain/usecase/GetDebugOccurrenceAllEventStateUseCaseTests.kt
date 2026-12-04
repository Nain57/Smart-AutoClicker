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
package com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventGroupState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportActionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportOverview

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Test

import kotlin.time.Duration.Companion.seconds

/** Tests for [GetDebugOccurrenceAllEventStateUseCase]. */
class GetDebugOccurrenceAllEventStateUseCaseTests {

    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDebuggingRepository: DebuggingRepository = mockk()

    /** The use case captures its flows at construction time, the mocks must be set up before. */
    private fun createUseCase(
        groups: List<EventGroup>?,
        occurrences: List<DebugReportEventOccurrence>?,
    ): GetDebugOccurrenceAllEventStateUseCase {
        every { mockDebuggingRepository.getLastReportOverview() } returns flowOf(
            groups?.let {
                DebugReportOverview(
                    scenarioId = SCENARIO_ID,
                    duration = 10.seconds,
                    frameCount = 10L,
                    averageFrameProcessingDuration = 0.1.seconds,
                    eventFulfilledCount = 0,
                    counterNames = emptySet(),
                )
            }
        )
        coEvery { mockSmartRepository.getEventGroups(SCENARIO_ID) } returns (groups ?: emptyList())
        every { mockDebuggingRepository.getLastReportEventsOccurrences() } returns flowOf(occurrences)

        return GetDebugOccurrenceAllEventStateUseCase(mockSmartRepository, mockDebuggingRepository)
    }

    private fun event(id: Long, groupId: Long, priority: Int, enabledOnStart: Boolean = true) =
        Event(
            id = Identifier(databaseId = id),
            groupId = Identifier(databaseId = groupId),
            name = "Event $id",
            enabledOnStart = enabledOnStart,
            actions = emptyList(),
            conditions = emptyList(),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0L,
            priority = priority,
        )

    private fun group(id: Long, priority: Int, vararg events: Event, enabledOnStart: Boolean = true) =
        EventGroup(
            id = Identifier(databaseId = id),
            scenarioId = Identifier(databaseId = SCENARIO_ID),
            name = "Group $id",
            enabledOnStart = enabledOnStart,
            priority = priority,
            events = events.toList(),
        )

    private fun occurrence(
        eventId: Long,
        vararg stateChanges: Pair<Long, Boolean>,
        groupChanges: List<Pair<Long, Boolean>> = emptyList(),
    ) =
        DebugReportEventOccurrence.Event(
            eventId = eventId,
            relativeTimestampMs = 0L,
            frameNumber = eventId,
            conditionsResults = emptyList(),
            counterChanges = emptyList(),
            eventStateChanges = stateChanges.map { (id, value) ->
                DebugReportActionResult.EventStateChange(eventId = id, newValue = value)
            },
            eventGroupStateChanges = groupChanges.map { (id, value) ->
                DebugReportActionResult.EventGroupStateChange(groupId = id, newValue = value)
            },
        )

    private fun state(id: Long, current: Boolean, previous: Boolean? = null) =
        DebugEventOccurrenceEventState(
            eventId = id,
            eventName = "Event $id",
            currentValue = current,
            previousValue = previous,
        )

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

    @Test
    fun noReport_returnsEmpty() = runTest {
        val useCase = createUseCase(groups = null, occurrences = null)

        assertEquals(emptyList<DebugEventOccurrenceEventGroupState>(), useCase(occurrence(1L)).first())
    }

    @Test
    fun groupsAndEvents_orderedByPriority() = runTest {
        val target = occurrence(1L)
        val useCase = createUseCase(
            groups = listOf(
                group(id = 20L, priority = 1, event(4L, 20L, priority = 1), event(3L, 20L, priority = 0)),
                group(id = 10L, priority = 0, event(2L, 10L, priority = 1), event(1L, 10L, priority = 0)),
            ),
            occurrences = listOf(target),
        )

        assertEquals(
            listOf(
                groupState(10L, true, state(1L, true), state(2L, true)),
                groupState(20L, true, state(3L, true), state(4L, true)),
            ),
            useCase(target).first(),
        )
    }

    @Test
    fun stateChanges_appliedUpToRequestedOccurrence() = runTest {
        val before = occurrence(1L, 2L to false)
        val target = occurrence(2L, 3L to true)
        val after = occurrence(3L, 1L to false)
        val useCase = createUseCase(
            groups = listOf(
                group(
                    id = 10L,
                    priority = 0,
                    event(1L, 10L, priority = 0),
                    event(2L, 10L, priority = 1),
                    event(3L, 10L, priority = 2, enabledOnStart = false),
                ),
            ),
            occurrences = listOf(before, target, after),
        )

        assertEquals(
            listOf(groupState(10L, true, state(1L, true), state(2L, false), state(3L, true, previous = false))),
            useCase(target).first(),
        )
    }

    @Test
    fun groupStateChanges_appliedUpToRequestedOccurrence() = runTest {
        val before = occurrence(1L, groupChanges = listOf(20L to true))
        val target = occurrence(2L, groupChanges = listOf(10L to false))
        val after = occurrence(3L, groupChanges = listOf(20L to false))
        val useCase = createUseCase(
            groups = listOf(
                group(id = 10L, priority = 0, event(1L, 10L, priority = 0)),
                group(id = 20L, priority = 1, event(2L, 20L, priority = 0), enabledOnStart = false),
            ),
            occurrences = listOf(before, target, after),
        )

        assertEquals(
            listOf(
                groupState(10L, false, state(1L, true), previous = true),
                groupState(20L, true, state(2L, true)),
            ),
            useCase(target).first(),
        )
    }

    @Test
    fun stateChangedTwiceInRequestedOccurrence_isNotChanged() = runTest {
        val target = occurrence(1L, 1L to false, 1L to true, groupChanges = listOf(10L to false, 10L to true))
        val useCase = createUseCase(
            groups = listOf(group(id = 10L, priority = 0, event(1L, 10L, priority = 0))),
            occurrences = listOf(target),
        )

        assertEquals(listOf(groupState(10L, true, state(1L, true))), useCase(target).first())
    }

    private companion object {
        const val SCENARIO_ID = 1L
    }
}
