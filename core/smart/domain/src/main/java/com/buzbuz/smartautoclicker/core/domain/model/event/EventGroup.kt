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
package com.buzbuz.smartautoclicker.core.domain.model.event

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.Completable
import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.base.interfaces.Prioritizable
import com.buzbuz.smartautoclicker.core.base.interfaces.areComplete

/**
 * A group of events in a scenario.
 *
 * @param id the unique identifier of the group.
 * @param scenarioId the identifier of the scenario containing this group.
 * @param name the name of the group.
 * @param enabledOnStart tells if the events of this group should be evaluated with the scenario, or if the group
 * should be enabled by an action.
 * @param priority the evaluation order of this group in the scenario.
 * @param events the events of this group, ordered by priority.
 */
data class EventGroup(
    override val id: Identifier,
    val scenarioId: Identifier,
    val name: String,
    val enabledOnStart: Boolean,
    override var priority: Int,
    val events: List<Event>,
): Identifiable, Completable, Prioritizable {

    override fun isComplete(): Boolean =
        name.isNotEmpty() && events.areComplete()
}
