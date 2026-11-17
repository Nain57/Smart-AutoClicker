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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.normalizePriorities
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ActionsEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.base.ListEditor

import kotlinx.coroutines.flow.StateFlow

/**
 * Editor for all events of the edited scenario, whatever their group is.
 *
 * Events are kept in a single flat list, each one referencing its group with [Event.groupId]. This allows operations
 * spanning the whole scenario (references cleanup, counter replacement, moving an event to another group) without
 * having to edit the groups themselves. Event priorities are relative to their group.
 */
internal class EventsEditor(
    private val onDeleteEvent: (Event) -> Unit,
    parentItem: StateFlow<Scenario?>,
): ListEditor<Event, Scenario>(canBeEmpty = true, parentItem = parentItem) {

    val conditionsEditor: ListEditor<Condition, Event> = ListEditor(
        onListUpdated = ::onEditedEventConditionsUpdated,
        canBeEmpty = false,
        parentItem = editedItem,
    )

    val actionsEditor: ActionsEditor<Event> = ActionsEditor(
        ::onEditedEventActionsUpdated,
        parentItem = editedItem
    )

    override fun startItemEdition(item: Event) {
        super.startItemEdition(item)
        conditionsEditor.startEdition(item.conditions)
        actionsEditor.startEdition(item.actions)
    }

    override fun deleteEditedItem() {
        val editedItem = editedItem.value ?: return
        onDeleteEvent(editedItem)
        super.deleteEditedItem()
    }

    override fun stopItemEdition() {
        actionsEditor.stopEdition()
        conditionsEditor.stopEdition()
        super.stopItemEdition()
    }

    /** Priorities are relative to the group: normalize each group independently, keeping the list order. */
    override fun normalizeList(items: List<Event>) {
        items.groupBy { event -> event.groupId }.values.forEach { groupEvents ->
            groupEvents.normalizePriorities()
        }
    }

    /** @return the events of a group in the edited list, ignoring the currently edited event if not upserted yet. */
    fun getGroupEvents(groupId: Identifier): List<Event> =
        editedList.value?.filter { event -> event.groupId == groupId } ?: emptyList()

    /**
     * Replace all events of a group.
     * Events of the group missing from [groupEvents] are removed, as well as all references to them.
     *
     * @param groupId the group containing the events.
     * @param groupEvents all events of the group, in their new order.
     */
    fun setGroupEvents(groupId: Identifier, groupEvents: List<Event>) {
        val events = editedList.value ?: return

        val newIds = groupEvents.map { it.id }.toSet()
        val removedIds = events
            .filter { event -> event.groupId == groupId && event.id !in newIds }
            .map { it.id }
            .toSet()

        val newEvents = buildList {
            addAll(events.filter { event -> event.groupId != groupId })
            addAll(groupEvents)
        }

        updateList(
            if (removedIds.isEmpty()) newEvents
            else newEvents.map { event -> event.withoutEventToggles(ToggleTarget.EVENT, removedIds) }
        )
    }

    /** Remove all events of a group, as well as all toggles targeting the group or its events. */
    fun deleteGroupEvents(groupId: Identifier) {
        val events = editedList.value ?: return

        val (groupEvents, otherEvents) = events.partition { event -> event.groupId == groupId }
        val removedEventIds = groupEvents.map { it.id }.toSet()

        updateList(
            otherEvents.map { event ->
                event
                    .withoutEventToggles(ToggleTarget.EVENT, removedEventIds)
                    .withoutEventToggles(ToggleTarget.EVENT_GROUP, setOf(groupId))
            }
        )
    }

    /**
     * Move events to another group, after its current events and keeping their relative order. Unlike
     * [setGroupEvents], the moved events keep their identifiers, and the references to them are kept.
     */
    fun moveEventsToGroup(eventIds: Set<Identifier>, groupId: Identifier) {
        val events = editedList.value ?: return

        val (movedEvents, otherEvents) = events.partition { event -> event.id in eventIds }
        if (movedEvents.isEmpty()) return

        updateList(otherEvents + movedEvents.map { event -> event.copy(groupId = groupId) })
    }

    fun deleteAllEventToggleReferencing(event: Event) {
        val events = editedList.value ?: return

        val newEvents = events.mapNotNull { scenarioEvent ->
            if (scenarioEvent.id == event.id) return@mapNotNull null // Skip same item
            scenarioEvent.withoutEventToggles(ToggleTarget.EVENT, setOf(event.id))
        }

        updateList(newEvents)
    }

    /** Event and group identifiers can have the same value, so the toggles are filtered by target kind too. */
    private fun Event.withoutEventToggles(target: ToggleTarget, targetIds: Set<Identifier>): Event =
        if (targetIds.isEmpty()) this
        else copy(
            actions = actions.map { action ->
                if (action is ToggleEvent) {
                    action.copy(
                        eventToggles = action.eventToggles.filterNot { eventToggle ->
                            eventToggle.toggleTarget == target && eventToggle.toggleTargetId in targetIds
                        }
                    )
                } else action
            }
        )

    private fun onEditedEventActionsUpdated(actions: List<Action>) {
        editedItem.value?.let { event ->
            updateEditedItem(event.copy(actions = actions))
        }
    }

    private fun onEditedEventConditionsUpdated(conditions: List<Condition>) {
        val editedEvent = editedItem.value ?: return

        actionsEditor.editedList.value?.let { actions ->
            val newActions = actions.toMutableList()
            actions.forEach { action ->
                when {
                    // Condition used as counter operation value was deleted, delete the action
                    action is ChangeCounter -> {
                        val value = action.operationValue
                        if (value is CounterOperationValue.Condition && value.conditionId != null &&
                            conditions.none { it.id == value.conditionId }) {
                            newActions.remove(action)
                        }
                    }

                    // Skip all other actions but clicks
                    action !is Click -> return@forEach

                    // Nothing to do on user selected position
                    action.position !is Position.Condition -> return@forEach

                    // Condition was referenced and used by an action, delete it
                    editedEvent.conditionOperator == AND && conditions.find { action.getClickOnConditionId() == it.id } == null ->
                        newActions.remove(action)

                    // Condition was referenced but not used by an action, delete the reference
                    editedEvent.conditionOperator == OR && action.getClickOnConditionId() != null ->
                        newActions[newActions.indexOf(action)] =
                            action.copy(position = Position.Condition(conditionId = null))
                }
            }

            actionsEditor.updateList(newActions)
        }

        editedItem.value?.let { event ->
            updateEditedItem(event.copy(conditions = conditions))
        }
    }
}
