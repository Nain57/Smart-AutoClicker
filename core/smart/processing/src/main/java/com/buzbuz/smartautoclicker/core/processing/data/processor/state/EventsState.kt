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
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent

interface IEventsState {

    fun isEventEnabled(eventId: Identifier): Boolean
    fun areAllEventsDisabled(): Boolean
    fun areAllScreenEventsDisabled(): Boolean
    fun areAllTriggerEventsDisabled(): Boolean

    fun getScreenEvents(): Collection<ScreenEvent>
    fun getTriggerEvents(): Collection<TriggerEvent>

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
    screenEvents: List<ScreenEvent>,
    triggerEvents: List<TriggerEvent>,
) : IEventsState {

    /** Monitor the state of all image events. */
    private val screenEventList: EventList<ScreenEvent> = EventList(screenEvents)
    /** Monitor the state of all trigger events. */
    private val triggerEventList: EventList<TriggerEvent> = EventList(triggerEvents)

    override fun setEventStateListener(listener: EventStateListener) {
        triggerEventList.eventEnabledListener = listener
        screenEventList.eventEnabledListener = listener
    }

    override fun isEventEnabled(eventId: Identifier): Boolean =
        triggerEventList.isEventEnabled(eventId) || screenEventList.isEventEnabled(eventId)

    override fun areAllEventsDisabled(): Boolean =
        screenEventList.areAllEventsDisabled() && triggerEventList.areAllEventsDisabled()

    override fun areAllScreenEventsDisabled(): Boolean =
        screenEventList.areAllEventsDisabled()

    override fun getScreenEvents(): Collection<ScreenEvent> =
        screenEventList.getEvents().sortedByPriority()

    override fun areAllTriggerEventsDisabled(): Boolean =
        triggerEventList.areAllEventsDisabled()

    override fun getTriggerEvents(): Collection<TriggerEvent> =
        triggerEventList.getEvents().toList()

    override fun enableEvent(eventId: Identifier) {
        screenEventList.enableEvent(eventId)
        triggerEventList.enableEvent(eventId)
    }

    override fun disableEvent(eventId: Identifier) {
        screenEventList.disableEvent(eventId)
        triggerEventList.disableEvent(eventId)
    }

    override fun toggleEvent(eventId: Identifier) {
        screenEventList.toggleEvent(eventId)
        triggerEventList.toggleEvent(eventId)
    }

    override fun enableAll() {
        screenEventList.enableAll()
        triggerEventList.enableAll()
    }

    override fun disableAll() {
        screenEventList.disableAll()
        triggerEventList.disableAll()
    }

    override fun toggleAll() {
        screenEventList.toggleAll()
        triggerEventList.toggleAll()
    }
}

private class EventList<T : Event>(events: List<T>) {

    /** Set of enabled events ids. */
    private val enabledEventsMap: MutableMap<Identifier, T> = mutableMapOf()
    /** Map of the all events. */
    private val eventsMap: Map<Identifier, T> = buildMap {
        events.forEach { event ->
            if (event.enabledOnStart) enabledEventsMap[event.id] = event
            put(event.id, event)
        }
    }

    var eventEnabledListener: EventStateListener? = null

    fun isEventEnabled(eventId: Identifier): Boolean =
        enabledEventsMap.containsKey(eventId)

    fun areAllEventsDisabled(): Boolean =
        enabledEventsMap.isEmpty()

    fun getEvents(): Collection<T> =
        eventsMap.values

    fun enableEvent(eventId: Identifier) {
        if (enabledEventsMap.containsKey(eventId)) return
        val event = eventsMap[eventId] ?: return

        enabledEventsMap[eventId] = event
        eventEnabledListener?.onEventEnabled(event)
    }

    fun disableEvent(eventId: Identifier) {
        if (!enabledEventsMap.containsKey(eventId)) return
        val event = eventsMap[eventId] ?: return

        enabledEventsMap.remove(eventId)
        eventEnabledListener?.onEventDisabled(event)
    }

    fun toggleEvent(eventId: Identifier) {
        if (enabledEventsMap.containsKey(eventId)) disableEvent(eventId)
        else enableEvent(eventId)
    }

    fun enableAll() {
        eventsMap.keys.forEach(::enableEvent)
    }

    fun disableAll() {
        eventsMap.keys.forEach(::disableEvent)
    }

    fun toggleAll() {
        eventsMap.keys.forEach(::toggleEvent)
    }
}
