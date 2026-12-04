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
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventGroupState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Get the state of all event groups, and of their events, at the given event occurrence.
 * The groups are ordered by priority, and so are the events of each group.
 */
class GetDebugOccurrenceAllEventStateUseCase @Inject constructor(
    private val smartRepository: SmartRepository,
    debuggingRepository: DebuggingRepository,
) {

    private val groups: Flow<List<EventGroup>?> = debuggingRepository.getLastReportOverview()
        .map { overview ->
            overview ?: return@map null
            smartRepository.getEventGroups(overview.scenarioId)
                .sortedBy { group -> group.priority }
                .map { group -> group.copy(events = group.events.sortedBy { event -> event.priority }) }
        }

    private val eventOccurrences: Flow<List<DebugReportEventOccurrence>?> =
        debuggingRepository.getLastReportEventsOccurrences()

    operator fun invoke(eventOccurrence: DebugReportEventOccurrence): Flow<List<DebugEventOccurrenceEventGroupState>> =
        combine(groups, eventOccurrences) { groups, occurrences ->
            if (groups == null || occurrences == null) return@combine emptyList()

            val groupsState: MutableMap<Long, ItemState> = mutableMapOf()
            val eventsState: MutableMap<Long, ItemState> = mutableMapOf()
            groups.forEach { group ->
                groupsState[group.id.databaseId] = ItemState(group.enabledOnStart)
                group.events.forEach { event -> eventsState[event.id.databaseId] = ItemState(event.enabledOnStart) }
            }

            // Update states up to requested event occurrence
            var isRequestedOccurrence: Boolean
            for (occurrence in occurrences) {
                isRequestedOccurrence = occurrence == eventOccurrence

                occurrence.eventGroupStateChanges.forEach { stateChange ->
                    groupsState.applyChange(stateChange.groupId, stateChange.newValue, isRequestedOccurrence)
                }
                occurrence.eventStateChanges.forEach { stateChange ->
                    eventsState.applyChange(stateChange.eventId, stateChange.newValue, isRequestedOccurrence)
                }

                if (isRequestedOccurrence) break
            }

            groups.map { group ->
                val groupState = groupsState.getValue(group.id.databaseId)
                DebugEventOccurrenceEventGroupState(
                    groupId = group.id.databaseId,
                    groupName = group.name,
                    currentValue = groupState.current,
                    previousValue = groupState.previous,
                    events = group.events.map { event ->
                        val eventState = eventsState.getValue(event.id.databaseId)
                        DebugEventOccurrenceEventState(
                            eventId = event.id.databaseId,
                            eventName = event.name,
                            currentValue = eventState.current,
                            previousValue = eventState.previous,
                        )
                    },
                )
            }
        }

    /**
     * Changes from the requested occurrence keep the value it had before, unless they cancel each other out, as an
     * action toggling the same item twice.
     */
    private fun MutableMap<Long, ItemState>.applyChange(id: Long, newValue: Boolean, isRequestedOccurrence: Boolean) {
        val state = get(id) ?: return
        put(
            id,
            ItemState(
                current = newValue,
                previous = if (isRequestedOccurrence) (state.previous ?: state.current).takeIf { it != newValue } else null,
            ),
        )
    }

    private data class ItemState(val current: Boolean, val previous: Boolean? = null)
}
