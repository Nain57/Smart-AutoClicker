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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.data

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.sortedByPriority
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events.EventGroupsEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events.EventsEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest

/**
 * Keep track of all changes in the edited scenario.
 *
 * The event groups and the events are edited in two separate flat lists: each event references its group with
 * [Event.groupId], and the events are attached back to their groups when the scenario content is read. Groups and
 * events editions are independent, an event can be edited with or without an edited group.
 *
 * Cancelling the edition of a group restores the events of this group as they were when the group edition started.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScenarioEditor {

    private val referenceScenario: MutableStateFlow<Scenario?> = MutableStateFlow(null)
    private val _editedScenario: MutableStateFlow<Scenario?> = MutableStateFlow(null)

    private val _currentEventEditor: MutableStateFlow<EventsEditor?> = MutableStateFlow(null)

    val editedScenario: StateFlow<Scenario?> = _editedScenario
    val editedScenarioState: Flow<EditedElementState<Scenario>> = combine(referenceScenario, _editedScenario) { ref, edit ->
        val hasChanged =
            if (ref == null || edit == null) false
            else ref != edit

        val canBeSaved = edit != null && edit.name.isNotEmpty()

        EditedElementState(edit, hasChanged, canBeSaved)
    }

    private val eventGroupsEditor = EventGroupsEditor(editedScenario)
    private val eventsEditor = EventsEditor(::deleteAllReferencesToEvent, editedScenario)
    private val counterListEditor = CountersEditor()

    /** Events of the edited group when its edition started. Null when no group is edited. */
    private var editedGroupEventsSnapshot: List<Event>? = null

    /** The events editor, set only while an event is edited. */
    val currentEventEditor: StateFlow<EventsEditor?> = _currentEventEditor

    val allEditedCounters: StateFlow<List<Counter>?> = counterListEditor.editedList
    val editedCountersListState: Flow<EditedListState<Counter>> = counterListEditor.listState

    // --- Event groups

    val allEditedEventGroups: Flow<List<EventGroup>> =
        combine(eventGroupsEditor.allEditedItems, eventsEditor.allEditedItems, ::attachEvents)

    val editedEventGroupListState: Flow<EditedListState<EventGroup>> =
        combine(eventGroupsEditor.listState, eventsEditor.allEditedItems) { groupsState, events ->
            groupsState.copy(value = groupsState.value?.let { groups -> attachEvents(groups, events) })
        }

    val editedEventGroupState: Flow<EditedElementState<EventGroup>> =
        combine(eventGroupsEditor.editedItemState, eventsEditor.allEditedItems) { groupState, events ->
            groupState.copy(value = groupState.value?.let { group -> attachGroupEvents(group, events) })
        }

    val editedEventGroup: StateFlow<EventGroup?> = eventGroupsEditor.editedItem

    // --- Events

    val allEditedEvents: Flow<List<Event>> = eventsEditor.allEditedItems

    val editedEventListState: Flow<EditedListState<Event>> = eventsEditor.listState

    val editedEvent: Flow<Event?> = currentEventEditor.flatMapLatest { eventsEditor ->
        eventsEditor?.editedItem ?: emptyFlow()
    }

    val editedEventState: Flow<EditedElementState<Event>> = currentEventEditor.flatMapLatest { eventsEditor ->
        eventsEditor?.editedItemState ?: emptyFlow()
    }


    fun startEdition(scenario: Scenario, eventGroups: List<EventGroup>, counters: List<Counter>) {
        referenceScenario.value = scenario
        _editedScenario.value = scenario

        counterListEditor.startEdition(counters)
        eventGroupsEditor.startGroupsEdition(eventGroups.sortedByPriority().toList())
        eventsEditor.startEdition(
            eventGroups.flatMap { group ->
                group.events
                    .sortedByPriority()
                    .map { event -> if (event.groupId == group.id) event else event.copy(groupId = group.id) }
            }
        )
    }

    fun stopEdition() {
        stopEventEdition()
        editedGroupEventsSnapshot = null

        eventsEditor.stopEdition()
        eventGroupsEditor.stopEdition()
        counterListEditor.stopEdition()

        referenceScenario.value = null
        _editedScenario.value = null
    }

    fun updateEditedScenario(item: Scenario) {
        _editedScenario.value ?: return
        _editedScenario.value = item
    }

    // --- Event groups

    fun startEventGroupEdition(group: EventGroup) {
        eventGroupsEditor.startItemEdition(group)
        if (eventGroupsEditor.isItemEditionStarted()) {
            editedGroupEventsSnapshot = eventsEditor.getGroupEvents(group.id)
        }
    }

    fun updateEditedEventGroup(group: EventGroup) =
        eventGroupsEditor.updateEditedGroup(group)

    fun upsertEditedEventGroup() {
        eventGroupsEditor.editedItem.value ?: return

        editedGroupEventsSnapshot = null
        eventGroupsEditor.upsertEditedItem()
    }

    fun deleteEditedEventGroup() {
        val group = eventGroupsEditor.editedItem.value ?: return

        stopEventEditionIfInGroup(group.id)
        editedGroupEventsSnapshot = null
        eventsEditor.deleteGroupEvents(group.id)
        eventGroupsEditor.deleteEditedItem()
    }

    /** Stop the edition of the group. If it wasn't upserted or deleted, its events are restored. */
    fun stopEventGroupEdition() {
        val group = eventGroupsEditor.editedItem.value
        val snapshot = editedGroupEventsSnapshot

        if (group != null && snapshot != null) {
            stopEventEditionIfInGroup(group.id)
            eventsEditor.setGroupEvents(group.id, snapshot)
        }

        editedGroupEventsSnapshot = null
        eventGroupsEditor.stopItemEdition()
    }

    fun updateEventGroupsOrder(groups: List<EventGroup>) {
        eventGroupsEditor.updateGroupsOrder(groups)
    }

    fun getAllEditedEventGroups(): List<EventGroup> =
        attachEvents(eventGroupsEditor.getAllEditedItems(), eventsEditor.getAllEditedItems())

    fun getEditedEventGroup(): EventGroup? =
        eventGroupsEditor.editedItem.value?.let { group -> attachGroupEvents(group, eventsEditor.getAllEditedItems()) }

    // --- Events

    fun startEventEdition(event: Event) {
        _currentEventEditor.value = eventsEditor
        eventsEditor.startItemEdition(event)
    }

    fun updateEditedEvent(event: Event) =
        currentEventEditor.value?.updateEditedItem(event)

    fun updateActionsOrder(actions: List<Action>) =
        currentEventEditor.value?.actionsEditor?.updateList(actions)

    fun updateConditionsOrder(conditions: List<Condition>) =
        currentEventEditor.value?.conditionsEditor?.updateOrder(conditions)

    fun updateConditions(conditions: List<Condition>) =
        currentEventEditor.value?.conditionsEditor?.updateList(conditions)

    /** Replace the conditions and the actions of the edited event, such as to restore a previous state. */
    fun setEditedEventChildren(conditions: List<Condition>, actions: List<Action>) {
        val eventEditor = currentEventEditor.value ?: return
        eventEditor.conditionsEditor.updateList(conditions)
        eventEditor.actionsEditor.updateList(actions)
    }

    fun upsertEditedEvent() =
        currentEventEditor.value?.upsertEditedItem()

    fun deleteEditedEvent() =
        currentEventEditor.value?.deleteEditedItem()

    fun stopEventEdition() {
        currentEventEditor.value?.stopItemEdition()
        _currentEventEditor.value = null
    }

    /** Update the order of the events of a group. */
    fun updateGroupEventsOrder(groupId: Identifier, groupEvents: List<Event>) {
        eventsEditor.setGroupEvents(groupId, groupEvents)
    }

    /** Move events to the end of another group. */
    fun moveEventsToGroup(eventIds: Set<Identifier>, groupId: Identifier) {
        eventsEditor.moveEventsToGroup(eventIds, groupId)
    }

    fun getAllEditedEvents(): List<Event> =
        eventsEditor.getAllEditedItems()

    fun getEditedGroupEventsCount(groupId: Identifier): Int =
        eventsEditor.getGroupEvents(groupId).size

    // --- Counters

    fun getCounter(name: String): Counter? =
        counterListEditor.getCounter(name)

    fun addCounter(item: Counter) {
        counterListEditor.addCounter(item)
    }

    fun updateCounter(item: Counter) {
        counterListEditor.updateCounter(item)
    }

    fun deleteCounter(item: Counter) {
        counterListEditor.deleteEditedCounter(item)
    }

    fun saveCountersEditionAsReference() {
        counterListEditor.saveEditionAsReference()
    }

    fun getAllEditedCounters(): List<Counter> =
        counterListEditor.editedList.value ?: emptyList()

    private fun stopEventEditionIfInGroup(groupId: Identifier) {
        if (eventsEditor.editedItem.value?.groupId == groupId) stopEventEdition()
    }

    private fun deleteAllReferencesToEvent(event: Event) {
        eventsEditor.deleteAllEventToggleReferencing(event)
    }

    private fun attachEvents(groups: List<EventGroup>, events: List<Event>): List<EventGroup> {
        val eventsByGroup = events.groupBy { event -> event.groupId }
        return groups
            .sortedByPriority()
            .map { group -> group.copy(events = eventsByGroup[group.id]?.sortedByPriority()?.toList() ?: emptyList()) }
    }

    private fun attachGroupEvents(group: EventGroup, events: List<Event>): EventGroup =
        group.copy(
            events = events
                .filter { event -> event.groupId == group.id }
                .sortedByPriority()
                .toList()
        )
}
