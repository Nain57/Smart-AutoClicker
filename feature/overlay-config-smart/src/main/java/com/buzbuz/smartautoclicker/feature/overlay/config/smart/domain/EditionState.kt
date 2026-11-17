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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ScenarioEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedScenarioState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
internal class EditionState internal constructor(
    private val editor: ScenarioEditor,
) : IEditionState {

    override val scenarioCompleteState: Flow<EditedElementState<EditedScenarioState>> =
        combine(
            editor.editedScenarioState,
            editor.editedEventGroupListState,
            editor.editedEventListState,
            editor.editedCountersListState,
        ) { scenario, groups, events, counters ->

            if (scenario.value == null || groups.value == null || events.value == null || counters.value == null)
                return@combine EditedElementState(value = null, hasChanged = false, canBeSaved = false)

            EditedElementState(
                value = EditedScenarioState(scenario.value, groups.value),
                hasChanged = scenario.hasChanged || groups.hasChanged || events.hasChanged || counters.hasChanged,
                canBeSaved = scenario.canBeSaved && groups.canBeSaved && events.canBeSaved && counters.canBeSaved
                        && events.value.isNotEmpty(),
            )
        }

    override val scenarioState: Flow<EditedElementState<Scenario>> =
        editor.editedScenarioState

    override val allEditedEventGroupsFlow: Flow<List<EventGroup>> =
        editor.allEditedEventGroups

    override val editedEventGroupsState: Flow<EditedListState<EventGroup>> =
        editor.editedEventGroupListState

    override val allEditedCountersFlow: Flow<List<Counter>> =
        editor.allEditedCounters.filterNotNull()

    override val editedCountersState: Flow<EditedListState<Counter>> =
        editor.editedCountersListState

    override val editedEventGroupState: Flow<EditedElementState<EventGroup>> =
        editor.editedEventGroupState

    override val allEditedEventsFlow: Flow<List<Event>> =
        editor.allEditedEvents

    override val editedEventsState: Flow<EditedListState<Event>> =
        editor.editedEventListState

    override val editedEventState: Flow<EditedElementState<Event>> =
        editor.editedEventState

    override val editedEventConditionsState: Flow<EditedListState<Condition>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.conditionsEditor?.listState ?: emptyFlow()
        }

    override val editedEventScreenConditionsState: Flow<EditedListState<ScreenCondition>> =
        editedEventConditionsState.map { listState -> listState.filterIsInstance<ScreenCondition>() }

    override val editedScreenConditionState: Flow<EditedElementState<ScreenCondition>> =
        editedConditionState<ScreenCondition>()

    override val editedEventTriggerConditionsState: Flow<EditedListState<TriggerCondition>> =
        editedEventConditionsState.map { listState -> listState.filterIsInstance<TriggerCondition>() }

    override val editedTriggerConditionState: Flow<EditedElementState<TriggerCondition>> =
        editedConditionState<TriggerCondition>()

    override val editedEventActionsState: Flow<EditedListState<Action>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.actionsEditor?.listState ?: emptyFlow()
        }

    override val editedActionState: Flow<EditedElementState<Action>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.actionsEditor?.editedItemState ?: emptyFlow()
        }

    override val editedActionIntentExtrasState: Flow<EditedListState<IntentExtra<out Any>>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.actionsEditor?.intentExtraEditor?.listState  ?: emptyFlow()
        }

    override val editedIntentExtraState: Flow<EditedElementState<IntentExtra<out Any>>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.actionsEditor?.intentExtraEditor?.editedItemState  ?: emptyFlow()
        }

    override val editedActionEventTogglesState: Flow<EditedListState<EventToggle>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.actionsEditor?.eventToggleEditor?.listState  ?: emptyFlow()
        }

    override fun getScenario(): Scenario? =
        editor.editedScenario.value

    override fun getAllEditedCounters(): List<Counter> =
        editor.getAllEditedCounters()

    override fun getCounter(name: String): Counter? =
        editor.getCounter(name)

    override fun getAllEditedEventGroups(): List<EventGroup> =
        editor.getAllEditedEventGroups()

    override fun getEditedEventGroup(): EventGroup? =
        editor.getEditedEventGroup()

    override fun getAllEditedEvents(): List<Event> =
        editor.getAllEditedEvents()

    override fun getEditedEvent(): Event? =
        editor.currentEventEditor.value?.editedItem?.value

    @Suppress("UNCHECKED_CAST")
    override fun <T : Action> getEditedEventActions(): List<T>? =
        editor.currentEventEditor.value?.actionsEditor?.editedList?.value as List<T>?

    @Suppress("UNCHECKED_CAST")
    override fun <T : Condition> getEditedEventConditions(): List<T>? =
        editor.currentEventEditor.value?.conditionsEditor?.editedList?.value as List<T>?

    override fun getEditedEventScreenConditions(): List<ScreenCondition>? =
        editor.currentEventEditor.value?.conditionsEditor?.editedList?.value?.filterIsInstance<ScreenCondition>()

    @Suppress("UNCHECKED_CAST")
    override fun <T : Condition> getEditedCondition(): T? =
        editor.currentEventEditor.value?.conditionsEditor?.editedItem?.value as T?

    @Suppress("UNCHECKED_CAST")
    override fun <T : Action> getEditedAction(): T? =
        editor.currentEventEditor.value?.actionsEditor?.editedItem?.value as T?

    override fun getEditedIntentExtra(): IntentExtra<out Any>? =
        editor.currentEventEditor.value?.actionsEditor?.intentExtraEditor?.editedItem?.value

    override fun getEditedActionEventToggles(): List<EventToggle>? =
        editor.currentEventEditor.value?.actionsEditor?.editedItem?.value?.let { action ->
            if (action is ToggleEvent) action.eventToggles
            else null
        }

    override fun isEventIdValidInEditedScenario(eventId: Identifier): Boolean =
        getAllEditedEvents().find { eventId == it.id } != null

    override fun isEventGroupIdValidInEditedScenario(groupId: Identifier): Boolean =
        getAllEditedEventGroups().any { groupId == it.id }

    override fun isEditedEventReferencedByAction(): Boolean {
        val event = getEditedEvent() ?: return false
        return getAllEditedEvents().isAnyToggleReferencing(
            referencedEventIds = setOf(event.id),
            ignoredEventIds = setOf(event.id),
        )
    }

    override fun isEditedEventGroupReferencedByAction(): Boolean {
        val group = getEditedEventGroup() ?: return false
        val groupEventsIds = group.events.map { it.id }.toSet()

        return getAllEditedEvents().isAnyToggleReferencing(
            referencedEventIds = groupEventsIds,
            referencedGroupIds = setOf(group.id),
            ignoredEventIds = groupEventsIds,
        )
    }

    override fun isEditedConditionReferencedByAction(): Boolean {
        val event = getEditedEvent() ?: return false
        val condition = getEditedCondition<Condition>() ?: return false
        val actions = editor.currentEventEditor.value?.actionsEditor?.editedList?.value ?: return false

        return actions.any { action ->
            when (action) {
                is Click -> event.conditionOperator != OR && action.getClickOnConditionId() == condition.id
                is ChangeCounter -> {
                    val value = action.operationValue
                    value is CounterOperationValue.Condition && value.conditionId == condition.id
                }
                else -> false
            }
        }
    }

    private fun List<Event>.isAnyToggleReferencing(
        referencedEventIds: Set<Identifier>,
        referencedGroupIds: Set<Identifier> = emptySet(),
        ignoredEventIds: Set<Identifier>,
    ): Boolean =
        any { scenarioEvent ->
            if (scenarioEvent.id in ignoredEventIds) return@any false

            scenarioEvent.actions.any { action ->
                action is ToggleEvent && !action.toggleAll &&
                        action.eventToggles.any { toggle ->
                            when (toggle.toggleTarget) {
                                ToggleTarget.EVENT -> toggle.toggleTargetId in referencedEventIds
                                ToggleTarget.EVENT_GROUP -> toggle.toggleTargetId in referencedGroupIds
                            }
                        }
            }
        }

    private inline fun <reified T : Condition> editedConditionState(): Flow<EditedElementState<T>> =
        editor.currentEventEditor.flatMapLatest { eventEditor ->
            eventEditor?.conditionsEditor?.editedItemState
                ?.filter { state -> state.value == null || state.value is T }
                ?.map { state -> EditedElementState(state.value as T?, state.hasChanged, state.canBeSaved) }
                ?: emptyFlow()
        }
}

private inline fun <reified T : Condition> EditedListState<Condition>.filterIsInstance(): EditedListState<T> {
    val items = value ?: return EditedListState(null, emptyList(), hasChanged, canBeSaved)

    val filteredItems = mutableListOf<T>()
    val filteredValidity = mutableListOf<Boolean>()
    items.forEachIndexed { index, condition ->
        if (condition !is T) return@forEachIndexed
        filteredItems.add(condition)
        filteredValidity.add(itemValidity.getOrElse(index) { false })
    }

    return EditedListState(filteredItems, filteredValidity, hasChanged, canBeSaved)
}
