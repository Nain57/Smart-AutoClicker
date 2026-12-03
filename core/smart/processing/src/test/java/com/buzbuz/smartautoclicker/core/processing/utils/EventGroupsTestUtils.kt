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
package com.buzbuz.smartautoclicker.core.processing.utils

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup

private val TEST_SCENARIO_ID = Identifier(databaseId = 1L)

/**
 * Wraps the events into groups, one per distinct [Event.groupId], keeping the events order. Groups are enabled unless
 * listed in [disabledGroupIds]: EventsState requires an event's group to be enabled for the event to be enabled.
 */
internal fun List<Event>.toTestEventGroups(disabledGroupIds: Set<Identifier> = emptySet()): List<EventGroup> =
    groupBy { event -> event.groupId }
        .entries
        .mapIndexed { index, (groupId, events) ->
            EventGroup(
                id = groupId,
                scenarioId = TEST_SCENARIO_ID,
                name = "Group ${groupId.databaseId}",
                enabledOnStart = groupId !in disabledGroupIds,
                priority = index,
                events = events,
            )
        }
