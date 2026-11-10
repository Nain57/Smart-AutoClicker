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


interface IEventsState {

    fun isEventEnabled(eventId: Identifier): Boolean
    fun areAllEventsDisabled(): Boolean

    fun getEvents(): Collection<Event>

    fun enableAll()
    fun enableEvent(eventId: Identifier)
    fun disableAll()
    fun disableEvent(eventId: Identifier)
    fun toggleAll()
    fun toggleEvent(eventId: Identifier)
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
    events: List<Event>,
) : IEventsState {

    /** Set of enabled events ids. */
    private val enabledEventsMap: MutableMap<Identifier, Event> = mutableMapOf()
    /** Map of the all events. */
    private val eventsMap: Map<Identifier, Event> = buildMap {
        events.forEach { event ->
            if (event.enabledOnStart) enabledEventsMap[event.id] = event
            put(event.id, event)
        }
    }

    private var eventEnabledListener: EventStateListener? = null

    override fun setEventStateListener(listener: EventStateListener) {
        eventEnabledListener = listener
    }

    override fun isEventEnabled(eventId: Identifier): Boolean =
        enabledEventsMap.containsKey(eventId)

    override fun areAllEventsDisabled(): Boolean =
        enabledEventsMap.isEmpty()

    override fun getEvents(): Collection<Event> =
        eventsMap.values.sortedByPriority()

    override fun enableEvent(eventId: Identifier) {
        if (enabledEventsMap.containsKey(eventId)) return
        val event = eventsMap[eventId] ?: return

        enabledEventsMap[eventId] = event
        eventEnabledListener?.onEventEnabled(event)
    }

    override fun disableEvent(eventId: Identifier) {
        if (!enabledEventsMap.containsKey(eventId)) return
        val event = eventsMap[eventId] ?: return

        enabledEventsMap.remove(eventId)
        eventEnabledListener?.onEventDisabled(event)
    }

    override fun toggleEvent(eventId: Identifier) {
        if (enabledEventsMap.containsKey(eventId)) disableEvent(eventId)
        else enableEvent(eventId)
    }

    override fun enableAll() {
        eventsMap.keys.forEach(::enableEvent)
    }

    override fun disableAll() {
        eventsMap.keys.forEach(::disableEvent)
    }

    override fun toggleAll() {
        eventsMap.keys.forEach(::toggleEvent)
    }
}
