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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.CountersEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity

/** Names of the groups created for the events of a scenario serialized before the event groups. */
internal data class LegacyEventGroupNames(
    val trigger: String,
    val screen: String,
)

/**
 * Type of event before the event groups.
 *
 * Until the groups are created, the [CompleteEventEntity.event] of a legacy event references the temporary id of the
 * group it will be moved into, as there is no longer a type in the event itself.
 */
internal enum class LegacyEventType(val temporaryGroupId: Long) {
    IMAGE_EVENT(temporaryGroupId = -2),
    TRIGGER_EVENT(temporaryGroupId = -1),
}

/** A scenario serialized before the event groups, with all its events in a flat list. */
internal data class LegacyCompleteScenario(
    val scenario: ScenarioEntity,
    val events: List<CompleteEventEntity>,
    val counters: List<CountersEntity>,
)

/**
 * Moves the legacy events into groups, the same way the database migration from v25 to v26 does it.
 *
 * The former trigger events are moved into a trigger group, and the former screen events into a screen group. A group
 * is only created if the scenario has events of that kind, and group priorities start at 0 in that order: the screen
 * group has priority 1 after a trigger group, or 0 if it is the only group.
 *
 * Former trigger events are now evaluated in the same loop as screen events, so to keep their previous behaviour:
 * * they keep detecting, otherwise a fulfilled trigger would stop the evaluation of the screen events for the frame.
 * * they have no cooldown.
 * * they are ordered by name, as they were before, instead of the -1 priority they all shared.
 */
internal fun LegacyCompleteScenario.toCompleteScenario(groupNames: LegacyEventGroupNames): CompleteScenario {
    val triggerEvents = events
        .filter { completeEvent -> completeEvent.event.groupId == LegacyEventType.TRIGGER_EVENT.temporaryGroupId }
        .sortedWith(compareBy({ it.event.name }, { it.event.id }))
        .mapIndexed { index, completeEvent ->
            completeEvent.copy(
                event = completeEvent.event.copy(
                    priority = index,
                    executionFlow = EventExecutionFlowType.CONTINUE,
                    detectionCooldownMs = 0L,
                ),
            )
        }
    val screenEvents = events
        .filter { completeEvent -> completeEvent.event.groupId == LegacyEventType.IMAGE_EVENT.temporaryGroupId }

    return CompleteScenario(
        scenario = scenario,
        eventGroups = buildList {
            if (triggerEvents.isNotEmpty()) add(
                createGroup(
                    type = LegacyEventType.TRIGGER_EVENT,
                    name = groupNames.trigger,
                    priority = size,
                    events = triggerEvents,
                )
            )
            if (screenEvents.isNotEmpty()) add(
                createGroup(
                    type = LegacyEventType.IMAGE_EVENT,
                    name = groupNames.screen,
                    priority = size,
                    events = screenEvents,
                )
            )
        },
        counters = counters,
    )
}

private fun LegacyCompleteScenario.createGroup(
    type: LegacyEventType,
    name: String,
    priority: Int,
    events: List<CompleteEventEntity>,
): CompleteEventGroupEntity =
    CompleteEventGroupEntity(
        group = EventGroupEntity(
            id = type.temporaryGroupId,
            scenarioId = scenario.id,
            name = name,
            enabledOnStart = true,
            priority = priority,
        ),
        events = events,
    )
