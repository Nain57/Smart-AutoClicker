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
package com.buzbuz.smartautoclicker.core.processing.data.processor.state

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.sortedByPriority
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup


interface IEventsState {

    fun isEventEnabled(event: Event): Boolean
    fun areAllEventsDisabled(): Boolean

    fun getEvents(): Collection<Event>

    fun enableAll()
    fun enableEvent(eventId: Identifier)
    fun enableGroup(groupId: Identifier)
    fun disableAll()
    fun disableEvent(eventId: Identifier)
    fun disableGroup(groupId: Identifier)
    fun toggleAll()
    fun toggleEvent(eventId: Identifier)
    fun toggleGroup(groupId: Identifier)
    fun setEventStateListener(listener: EventStateListener)
}

interface EventStateListener {
    fun onEventEnabled(event: Event)
    fun onEventDisabled(event: Event)
}

/**
 * Handle the state of the scenario events.
 *
 * Maintains two maps:
 *  - the enabled events map: those are the events that will be processed.
 *  - the disabled events map: those are the events that will be skipped.
 * Handles the ToggleEvent actions and move the events between those maps accordingly.
 */
internal class EventsState(
    eventGroups: List<EventGroup>,
) : IEventsState {

    private val enabledGroupsIds: MutableSet<Identifier> = mutableSetOf()
    private val groupsMap: Map<Identifier, EventGroup> = buildMap {
        eventGroups.forEach { group ->
            if (group.enabledOnStart) enabledGroupsIds.add(group.id)
            put(group.id, group)
        }
    }

    private val enabledEventsIds: MutableSet<Identifier> = mutableSetOf()
    private val eventsMap: Map<Identifier, Event> = buildMap {
        eventGroups.forEach { group ->
            group.events.forEach { event ->
                if (event.enabledOnStart) enabledEventsIds.add(event.id)
                put(event.id, event)
            }
        }
    }

    private val orderedEventList: Collection<Event> = buildList {
        eventGroups.sortedByPriority().forEach { group ->
            addAll(group.events.sortedByPriority())
        }
    }

    private var eventEnabledListener: EventStateListener? = null

    override fun setEventStateListener(listener: EventStateListener) {
        eventEnabledListener = listener
    }

    override fun isEventEnabled(event: Event): Boolean =
        enabledGroupsIds.contains(event.groupId) && enabledEventsIds.contains(event.id)

    override fun areAllEventsDisabled(): Boolean =
        eventsMap.values.none(::isEventEnabled)

    override fun getEvents(): Collection<Event> =
        orderedEventList

    override fun enableGroup(groupId: Identifier) {
        if (enabledGroupsIds.contains(groupId)) return
        val group = groupsMap[groupId] ?: return

        enabledGroupsIds.add(groupId)
        eventEnabledListener?.let { listener ->
            group.events.forEach { event ->
                if (enabledEventsIds.contains(event.id)) listener.onEventEnabled(event)
            }
        }
    }

    override fun disableGroup(groupId: Identifier) {
        if (!enabledGroupsIds.contains(groupId)) return
        val group = groupsMap[groupId] ?: return

        enabledGroupsIds.remove(groupId)
        eventEnabledListener?.let { listener ->
            group.events.forEach { event ->
                if (enabledEventsIds.contains(event.id)) listener.onEventDisabled(event)
            }
        }
    }

    override fun toggleGroup(groupId: Identifier) {
        if (enabledGroupsIds.contains(groupId)) disableGroup(groupId)
        else enableGroup(groupId)
    }

    override fun enableEvent(eventId: Identifier) {
        if (enabledEventsIds.contains(eventId)) return
        val event = eventsMap[eventId] ?: return

        enabledEventsIds.add(eventId)
        if (enabledGroupsIds.contains(event.groupId)) eventEnabledListener?.onEventEnabled(event)
    }

    override fun disableEvent(eventId: Identifier) {
        if (!enabledEventsIds.contains(eventId)) return
        val event = eventsMap[eventId] ?: return

        enabledEventsIds.remove(eventId)
        if (enabledGroupsIds.contains(event.groupId)) eventEnabledListener?.onEventDisabled(event)
    }

    override fun toggleEvent(eventId: Identifier) {
        if (enabledEventsIds.contains(eventId)) disableEvent(eventId)
        else enableEvent(eventId)
    }

    override fun enableAll() = updateAll {
        enabledGroupsIds.addAll(groupsMap.keys)
        enabledEventsIds.addAll(eventsMap.keys)
    }

    override fun disableAll() = updateAll {
        enabledGroupsIds.clear()
        enabledEventsIds.clear()
    }

    override fun toggleAll() = updateAll {
        enabledGroupsIds.invertIn(groupsMap.keys)
        enabledEventsIds.invertIn(eventsMap.keys)
    }

    /**
     * Groups and events are updated together, so the listener is only notified of the events whose effective state
     * changed, instead of the intermediate states of a group then its events.
     */
    private fun updateAll(update: () -> Unit) {
        val previouslyEnabled = orderedEventList.filter(::isEventEnabled).mapTo(mutableSetOf()) { it.id }
        update()

        val listener = eventEnabledListener ?: return
        orderedEventList.forEach { event ->
            val wasEnabled = event.id in previouslyEnabled
            val isEnabled = isEventEnabled(event)
            when {
                !wasEnabled && isEnabled -> listener.onEventEnabled(event)
                wasEnabled && !isEnabled -> listener.onEventDisabled(event)
            }
        }
    }

    private fun MutableSet<Identifier>.invertIn(allIds: Set<Identifier>) {
        val inverted = allIds - this
        clear()
        addAll(inverted)
    }
}
