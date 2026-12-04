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
package com.buzbuz.smartautoclicker.feature.overlay.debugging

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportActionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason

internal fun testEvent(
    id: Long,
    name: String = "Event $id",
    conditions: List<Condition> = emptyList(),
    actions: List<Action> = emptyList(),
    priority: Int = 0,
): Event = Event(
    id = Identifier(id = id),
    groupId = Identifier(id = 1L),
    name = name,
    enabledOnStart = true,
    actions = actions,
    conditions = conditions,
    executionFlow = EventExecutionFlow.BREAK_FRAME,
    cooldownMs = 0,
    priority = priority,
)

internal fun testEventOccurrence(
    eventId: Long,
    relativeTimestampMs: Long = 0L,
    frameNumber: Long = 1L,
    conditionsResults: List<DebugReportConditionResult> = emptyList(),
    counterChanges: List<DebugReportActionResult.CounterChange> = emptyList(),
    eventStateChanges: List<DebugReportActionResult.EventStateChange> = emptyList(),
    eventGroupStateChanges: List<DebugReportActionResult.EventGroupStateChange> = emptyList(),
): DebugReportEventOccurrence.Event = DebugReportEventOccurrence.Event(
    eventId = eventId,
    relativeTimestampMs = relativeTimestampMs,
    frameNumber = frameNumber,
    conditionsResults = conditionsResults,
    counterChanges = counterChanges,
    eventStateChanges = eventStateChanges,
    eventGroupStateChanges = eventGroupStateChanges,
)

internal fun testHeldEventCheck(
    eventId: Long,
    relativeTimestampMs: Long = 0L,
    frameNumber: Long = 1L,
    conditionsResults: List<DebugReportConditionResult> = emptyList(),
    releaseReason: DebugReportHoldReleaseReason? = null,
    holdDurationMs: Long = 100L,
): DebugReportEventOccurrence.HeldEventCheck = DebugReportEventOccurrence.HeldEventCheck(
    eventId = eventId,
    relativeTimestampMs = relativeTimestampMs,
    frameNumber = frameNumber,
    conditionsResults = conditionsResults,
    releaseReason = releaseReason,
    holdDurationMs = holdDurationMs,
)
