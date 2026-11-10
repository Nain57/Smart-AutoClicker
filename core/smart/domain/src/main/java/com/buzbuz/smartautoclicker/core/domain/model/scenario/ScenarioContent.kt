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
package com.buzbuz.smartautoclicker.core.domain.model.scenario

import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup

/**
 * A scenario with all of its content.
 *
 * @param scenario the scenario.
 * @param eventGroups all event groups of the scenario, with their events, conditions and actions.
 * @param counters all counters of the scenario.
 */
data class ScenarioContent(
    val scenario: Scenario,
    val eventGroups: List<EventGroup>,
    val counters: List<Counter>,
) {

    /** All events of the scenario, from all groups. */
    val events: List<Event>
        get() = eventGroups.flatMap { group -> group.events }
}
