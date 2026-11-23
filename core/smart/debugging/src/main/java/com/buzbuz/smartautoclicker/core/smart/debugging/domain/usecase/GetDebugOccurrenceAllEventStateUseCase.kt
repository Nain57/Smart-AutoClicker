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

import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Get the state of all events at the given event occurrence.
 * The output will be ordered by group priority, then by event priority.
 */
class GetDebugOccurrenceAllEventStateUseCase @Inject constructor(
    private val smartRepository: SmartRepository,
    debuggingRepository: DebuggingRepository,
) {

    private val events: Flow<List<Event>?> = debuggingRepository.getLastReportOverview()
        .map { overview ->
            overview ?: return@map null
            smartRepository.getEventGroups(overview.scenarioId)
                .sortedBy { group -> group.priority }
                .flatMap { group -> group.events.sortedBy { event -> event.priority } }
        }

    private val eventOccurrences: Flow<List<DebugReportEventOccurrence>?> =
        debuggingRepository.getLastReportEventsOccurrences()

    operator fun invoke(eventOccurrence: DebugReportEventOccurrence): Flow<List<DebugEventOccurrenceEventState>> =
        combine(events, eventOccurrences) { events, occurrences ->
            if (events == null || occurrences == null) return@combine emptyList()

            // Initialize all events state, the map keeps the events order
            val eventsStateMap: MutableMap<Long, DebugEventOccurrenceEventState> = linkedMapOf()
            events.forEach { event ->
                eventsStateMap[event.id.databaseId] = DebugEventOccurrenceEventState(
                    eventId = event.id.databaseId,
                    eventName = event.name,
                    currentValue = event.enabledOnStart,
                )
            }

            // Update events state up to requested event occurrence
            var isRequestedOccurrence: Boolean
            for (occurrence in occurrences) {
                isRequestedOccurrence = occurrence == eventOccurrence

                occurrence.eventStateChanges.forEach { stateChange ->
                    val previousState = eventsStateMap[stateChange.eventId] ?: return@forEach
                    eventsStateMap[stateChange.eventId] = previousState.copy(
                        currentValue = stateChange.newValue,
                        previousValue = if (isRequestedOccurrence) !stateChange.newValue else null,
                    )
                }

                if (isRequestedOccurrence) break
            }

            eventsStateMap.values.toList()
        }
}
