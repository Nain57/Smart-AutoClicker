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
package com.buzbuz.smartautoclicker.core.database.mapper

import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup

internal object EventTestsData {

    const val EVENT_GROUP_SCENARIO_ID = ScenarioTestsData.SCENARIO_ID
    const val EVENT_GROUP_ID = 1337L
    const val EVENT_GROUP_NAME = "GroupName"
    const val EVENT_GROUP_ENABLED_ON_START = true

    const val EVENT_ID = 1667L
    const val EVENT_NAME = "EventName"
    const val EVENT_CONDITION_OPERATOR = AND
    const val EVENT_ENABLED_ON_START = true

    fun getNewEventGroupEntity(
        id: Long = EVENT_GROUP_ID,
        scenarioId: Long = EVENT_GROUP_SCENARIO_ID,
        name: String = EVENT_GROUP_NAME,
        enabledOnStart: Boolean = EVENT_GROUP_ENABLED_ON_START,
        priority: Int = 0,
    ) = EventGroupEntity(id, scenarioId, name, enabledOnStart, priority)

    fun getNewEventGroup(
        id: Long = EVENT_GROUP_ID,
        scenarioId: Long = EVENT_GROUP_SCENARIO_ID,
        name: String = EVENT_GROUP_NAME,
        enabledOnStart: Boolean = EVENT_GROUP_ENABLED_ON_START,
        priority: Int = 0,
        events: List<Event> = emptyList(),
    ) = EventGroup(id.asIdentifier(), scenarioId.asIdentifier(), name, enabledOnStart, priority, events)

    fun getNewEventEntity(
        id: Long = EVENT_ID,
        groupId: Long = EVENT_GROUP_ID,
        name: String = EVENT_NAME,
        @ConditionOperator conditionOperator: Int = EVENT_CONDITION_OPERATOR,
        enabledOnStart: Boolean = EVENT_ENABLED_ON_START,
        priority: Int = 0,
        keepDetecting: Boolean = false,
        cooldownMs: Long = 0,
    ) = EventEntity(id, groupId, name, conditionOperator, priority, enabledOnStart, keepDetecting, cooldownMs)

    fun getNewEvent(
        id: Long = EVENT_ID,
        groupId: Long = EVENT_GROUP_ID,
        name: String = EVENT_NAME,
        @ConditionOperator conditionOperator: Int = EVENT_CONDITION_OPERATOR,
        enabledOnStart: Boolean = EVENT_ENABLED_ON_START,
        actions: List<Action> = emptyList(),
        conditions: List<Condition> = emptyList(),
        priority: Int = 0,
        keepDetecting: Boolean = false,
        cooldownMs: Long = 0,
    ) = Event(id.asIdentifier(), groupId.asIdentifier(), name, conditionOperator, enabledOnStart, actions, conditions,
        keepDetecting, cooldownMs, priority)
}
