/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.processing.domain.trying

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario

internal sealed class ScenarioTry {

    internal abstract val scenario: Scenario
    internal abstract val eventGroups: List<EventGroup>
    internal abstract val counters: List<Counter>

    protected fun getTestEventGroup(events: List<Event>): EventGroup =
        EventGroup(
            id = Identifier(databaseId = 1),
            scenarioId = scenario.id,
            name = "",
            enabledOnStart = true,
            priority = 0,
            events = events,
        )
}

internal class ImageEventTry(
    override val scenario: Scenario,
    override val counters: List<Counter>,
    val event: Event,
) : ScenarioTry() {

    override val eventGroups: List<EventGroup> = listOf(getTestEventGroup(listOf(getTestEvent())))

    private fun getTestEvent(): Event =
        event.copy(
            groupId = Identifier(databaseId = 1),
            enabledOnStart = true,
            actions = event.actions.filter { action -> action.canBeTried() }
        )

    private fun Action.canBeTried(): Boolean =
        this !is ToggleEvent
}

internal class ScreenConditionTry(
    override val scenario: Scenario,
    override val counters: List<Counter>,
    val condition: ScreenCondition,
) : ScenarioTry() {

    override val eventGroups: List<EventGroup> = listOf(getTestEventGroup(listOf(getTestImageEvent())))

    private fun getTestImageEvent(): Event {
        val tryEventId = Identifier(databaseId = 1L)
        return Event(
            id = tryEventId,
            groupId = Identifier(databaseId = 1L),
            name = "Test Event",
            conditionOperator = AND,
            enabledOnStart = true,
            priority = 0,
            // Alone in its event, the condition must not keep the link of its position in its original event
            conditions = listOf(condition.copyCondition(eventId = tryEventId, link = ConditionLink())),
            actions = listOf(getTestPauseAction(tryEventId)),
            keepDetecting = false,
            cooldownMs = 0L,
        )
    }

    private fun getTestPauseAction(eventId: Identifier): Pause =
        Pause(
            id = Identifier(databaseId = 1L),
            eventId = eventId,
            name = "Test Pause",
            pauseDuration = 500L,
            priority = 0,
        )
}

internal class ActionTry(
    override val scenario: Scenario,
    override val counters: List<Counter>,
    val action: Action,
) : ScenarioTry() {

    override val eventGroups: List<EventGroup> = listOf(getTestEventGroup(listOf(getTestTriggerEvent())))

    private fun getTestTriggerEvent(): Event {
        val tryEventId = Identifier(databaseId = 1L)
        return Event(
            id = tryEventId,
            groupId = Identifier(databaseId = 1L),
            name = "Test Event",
            conditionOperator = AND,
            enabledOnStart = true,
            conditions = listOf(getTestTriggerCondition(tryEventId)),
            actions = listOf(action, getStopScenarioAction(tryEventId)),
            keepDetecting = false,
            cooldownMs = 0L,
            priority = 0,
        )
    }

    private fun getStopScenarioAction(eventId: Identifier): ToggleEvent =
        ToggleEvent(
            id = Identifier(databaseId = 1L),
            eventId = eventId,
            name = "Test Stop",
            priority = 0,
            toggleAll = true,
            toggleAllType = ToggleEvent.ToggleType.DISABLE,
        )

    private fun getTestTriggerCondition(eventId: Identifier): TriggerCondition.OnTimerReached =
        TriggerCondition.OnTimerReached(
            id = Identifier(databaseId = 1L),
            eventId = eventId,
            name = "Test timer reached",
            durationMs = 500L,
            restartWhenReached = false,
            priority = 0,
        )
}