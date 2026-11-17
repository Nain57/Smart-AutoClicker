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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario

import kotlinx.coroutines.flow.Flow

interface IEditionState {

    // Edited Scenario
    val scenarioCompleteState: Flow<EditedElementState<EditedScenarioState>>
    val scenarioState: Flow<EditedElementState<Scenario>>

    // Edited Scenario child items (EventGroups and Counters)
    /** All event groups of the scenario, with their events, ordered by priority. */
    val allEditedEventGroupsFlow: Flow<List<EventGroup>>
    /** State of the event groups list, with their events, ordered by priority. */
    val editedEventGroupsState: Flow<EditedListState<EventGroup>>
    val allEditedCountersFlow: Flow<List<Counter>>
    val editedCountersState: Flow<EditedListState<Counter>>

    // Edited Event Group
    /** State of the edited group, with its events ordered by priority. */
    val editedEventGroupState: Flow<EditedElementState<EventGroup>>

    // Events, from all groups
    val allEditedEventsFlow: Flow<List<Event>>
    val editedEventsState: Flow<EditedListState<Event>>

    // Edited Event
    val editedEventState: Flow<EditedElementState<Event>>

    // Edited Event child conditions
    val editedEventConditionsState: Flow<EditedListState<Condition>>
    val editedEventScreenConditionsState: Flow<EditedListState<ScreenCondition>>
    val editedScreenConditionState: Flow<EditedElementState<ScreenCondition>>
    val editedEventTriggerConditionsState: Flow<EditedListState<TriggerCondition>>
    val editedTriggerConditionState: Flow<EditedElementState<TriggerCondition>>

    // Edited Event child Actions
    val editedEventActionsState: Flow<EditedListState<Action>>
    val editedActionState: Flow<EditedElementState<Action>>

    // Edited Actions child items (IntentExtra and EventToggles)
    val editedActionIntentExtrasState: Flow<EditedListState<IntentExtra<out Any>>>
    val editedIntentExtraState: Flow<EditedElementState<IntentExtra<out Any>>>
    val editedActionEventTogglesState: Flow<EditedListState<EventToggle>>

    // Edited items getters
    fun getScenario(): Scenario?
    fun getAllEditedCounters(): List<Counter>
    fun getCounter(name: String): Counter?
    fun getAllEditedEventGroups(): List<EventGroup>
    fun getEditedEventGroup(): EventGroup?
    fun getAllEditedEvents(): List<Event>
    fun getEditedEvent(): Event?
    fun <T : Action> getEditedEventActions(): List<T>?
    fun <T : Condition> getEditedEventConditions(): List<T>?
    fun getEditedEventScreenConditions(): List<ScreenCondition>?
    fun <T : Condition> getEditedCondition(): T?
    fun <T : Action> getEditedAction(): T?
    fun getEditedIntentExtra(): IntentExtra<out Any>?
    fun getEditedActionEventToggles(): List<EventToggle>?


    /** Check if this event id is set for one of the edited events. */
    fun isEventIdValidInEditedScenario(eventId: Identifier): Boolean

    /** Check if this group id is set for one of the edited event groups. */
    fun isEventGroupIdValidInEditedScenario(groupId: Identifier): Boolean

    /** Check if the edited Event is referenced by an Action in the edited scenario. */
    fun isEditedEventReferencedByAction(): Boolean

    /** Check if the edited Event Group, or one of its events, is referenced by an Action outside of this group. */
    fun isEditedEventGroupReferencedByAction(): Boolean

    /**
     * Check if the edited Condition is referenced by an Action in the edited event that will be deleted with it.
     * Click references are ignored if the edited event is set to OR, ChangeCounter references are always considered.
     */
    fun isEditedConditionReferencedByAction(): Boolean
}