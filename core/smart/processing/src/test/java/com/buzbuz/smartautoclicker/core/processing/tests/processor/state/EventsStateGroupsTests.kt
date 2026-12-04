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
package com.buzbuz.smartautoclicker.core.processing.tests.processor.state

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.EventStateListener
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.EventsState

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the [EventGroup] related behaviour of [EventsState]. */
class EventsStateGroupsTests {

    private class RecordingListener : EventStateListener {
        val enabled = mutableListOf<Identifier>()
        val disabled = mutableListOf<Identifier>()

        override fun onEventEnabled(event: Event) { enabled.add(event.id) }
        override fun onEventDisabled(event: Event) { disabled.add(event.id) }

        val eventToggles = mutableListOf<Pair<Identifier, Boolean>>()
        val groupToggles = mutableListOf<Pair<Identifier, Boolean>>()

        override fun onEventToggled(event: Event, isEnabled: Boolean) { eventToggles.add(event.id to isEnabled) }
        override fun onGroupToggled(group: EventGroup, isEnabled: Boolean) { groupToggles.add(group.id to isEnabled) }
    }

    private fun newEvent(id: Long, groupId: Long, enabledOnStart: Boolean = true, priority: Int = 0) = Event(
        id = Identifier(databaseId = id),
        groupId = Identifier(databaseId = groupId),
        name = "Event $id",
        actions = emptyList(),
        conditions = emptyList(),
        enabledOnStart = enabledOnStart,
        priority = priority,
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0L,
    )

    private fun newGroup(id: Long, enabledOnStart: Boolean, events: List<Event>, priority: Int = 0) = EventGroup(
        id = Identifier(databaseId = id),
        scenarioId = Identifier(databaseId = 1L),
        name = "Group $id",
        enabledOnStart = enabledOnStart,
        priority = priority,
        events = events,
    )

    private fun EventsState.withListener(): RecordingListener =
        RecordingListener().also(::setEventStateListener)

    // ---- Initial state ----

    @Test
    fun groupDisabledOnStart_eventsEnabledOnStart_areDisabled() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))

        assertFalse(state.isEventEnabled(event))
        assertTrue(state.areAllEventsDisabled())
    }

    @Test
    fun groupEnabledOnStart_eventDisabledOnStart_isDisabled() {
        val event = newEvent(id = 1L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = true, events = listOf(event))))

        assertFalse(state.isEventEnabled(event))
    }

    @Test
    fun areAllEventsDisabled_enabledEventsOnlyInDisabledGroups_isTrue() {
        val enabledEventInDisabledGroup = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEventInEnabledGroup = newEvent(id = 2L, groupId = 200L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = false, events = listOf(enabledEventInDisabledGroup)),
            newGroup(id = 200L, enabledOnStart = true, events = listOf(disabledEventInEnabledGroup)),
        ))

        assertTrue(state.areAllEventsDisabled())
    }

    // ---- enableGroup ----

    @Test
    fun enableGroup_enablesOnlyItsEnabledEvents_andNotifiesThem() {
        val enabledEvent = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEvent = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = false, events = listOf(enabledEvent, disabledEvent)),
        ))
        val listener = state.withListener()

        state.enableGroup(Identifier(databaseId = 100L))

        assertTrue(state.isEventEnabled(enabledEvent))
        assertFalse(state.isEventEnabled(disabledEvent))
        assertFalse(state.areAllEventsDisabled())
        assertEquals(listOf(enabledEvent.id), listener.enabled)
        assertTrue(listener.disabled.isEmpty())
    }

    @Test
    fun enableGroup_alreadyEnabled_doesNotNotify() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = true, events = listOf(event))))
        val listener = state.withListener()

        state.enableGroup(Identifier(databaseId = 100L))

        assertTrue(state.isEventEnabled(event))
        assertTrue(listener.enabled.isEmpty())
    }

    @Test
    fun enableGroup_doesNotAffectOtherGroups() {
        val event1 = newEvent(id = 1L, groupId = 100L)
        val event2 = newEvent(id = 2L, groupId = 200L)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = false, events = listOf(event1)),
            newGroup(id = 200L, enabledOnStart = false, events = listOf(event2)),
        ))

        state.enableGroup(Identifier(databaseId = 100L))

        assertTrue(state.isEventEnabled(event1))
        assertFalse(state.isEventEnabled(event2))
    }

    @Test
    fun enableGroup_unknownGroup_isNoOp() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))
        val listener = state.withListener()

        state.enableGroup(Identifier(databaseId = 999L))

        assertFalse(state.isEventEnabled(event))
        assertTrue(listener.enabled.isEmpty())
    }

    @Test
    fun enableGroup_groupIdEqualToEventId_doesNotEnableThatEvent() {
        // Group 1 shares its id value with event 1, which is disabled and in another group
        val disabledEvent = newEvent(id = 1L, groupId = 200L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 1L, enabledOnStart = false, events = emptyList()),
            newGroup(id = 200L, enabledOnStart = true, events = listOf(disabledEvent)),
        ))

        state.enableGroup(Identifier(databaseId = 1L))

        assertFalse(state.isEventEnabled(disabledEvent))
    }

    // ---- disableGroup ----

    @Test
    fun disableGroup_disablesItsEvents_andNotifiesOnlyEnabledOnes() {
        val enabledEvent = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEvent = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = true, events = listOf(enabledEvent, disabledEvent)),
        ))
        val listener = state.withListener()

        state.disableGroup(Identifier(databaseId = 100L))

        assertFalse(state.isEventEnabled(enabledEvent))
        assertTrue(state.areAllEventsDisabled())
        assertEquals(listOf(enabledEvent.id), listener.disabled)
        assertTrue(listener.enabled.isEmpty())
    }

    @Test
    fun disableGroup_alreadyDisabled_doesNotNotify() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))
        val listener = state.withListener()

        state.disableGroup(Identifier(databaseId = 100L))

        assertTrue(listener.disabled.isEmpty())
    }

    @Test
    fun disableThenEnableGroup_restoresEventsIndividualState() {
        val enabledEvent = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEvent = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = true, events = listOf(enabledEvent, disabledEvent)),
        ))

        state.disableGroup(Identifier(databaseId = 100L))
        state.enableGroup(Identifier(databaseId = 100L))

        assertTrue(state.isEventEnabled(enabledEvent))
        assertFalse(state.isEventEnabled(disabledEvent))
    }

    // ---- toggleGroup ----

    @Test
    fun toggleGroup_fromEnabled_disablesGroup() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = true, events = listOf(event))))

        state.toggleGroup(Identifier(databaseId = 100L))

        assertFalse(state.isEventEnabled(event))
    }

    @Test
    fun toggleGroup_fromDisabled_enablesGroup() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))

        state.toggleGroup(Identifier(databaseId = 100L))

        assertTrue(state.isEventEnabled(event))
    }

    // ---- Event toggles inside a disabled group ----

    @Test
    fun enableEvent_inDisabledGroup_staysDisabled_andDoesNotNotify() {
        val event = newEvent(id = 1L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))
        val listener = state.withListener()

        state.enableEvent(event.id)

        assertFalse(state.isEventEnabled(event))
        assertTrue(listener.enabled.isEmpty())
    }

    @Test
    fun enableEvent_inDisabledGroup_isEnabledOnceGroupIsEnabled() {
        val event = newEvent(id = 1L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))
        val listener = state.withListener()

        state.enableEvent(event.id)
        state.enableGroup(Identifier(databaseId = 100L))

        assertTrue(state.isEventEnabled(event))
        assertEquals(listOf(event.id), listener.enabled)
    }

    @Test
    fun disableEvent_inDisabledGroup_doesNotNotify_andStaysDisabledOnceGroupIsEnabled() {
        val event = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))
        val listener = state.withListener()

        state.disableEvent(event.id)
        state.enableGroup(Identifier(databaseId = 100L))

        assertFalse(state.isEventEnabled(event))
        assertTrue(listener.disabled.isEmpty())
        assertTrue(listener.enabled.isEmpty())
    }

    // ---- All ----

    @Test
    fun enableAll_enablesDisabledGroupsAndEvents_andNotifiesEachEventOnce() {
        val eventInDisabledGroup = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEventInDisabledGroup = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val disabledEventInEnabledGroup = newEvent(id = 3L, groupId = 200L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = false, events = listOf(eventInDisabledGroup, disabledEventInDisabledGroup)),
            newGroup(id = 200L, enabledOnStart = true, events = listOf(disabledEventInEnabledGroup)),
        ))
        val listener = state.withListener()

        state.enableAll()

        assertTrue(state.isEventEnabled(eventInDisabledGroup))
        assertTrue(state.isEventEnabled(disabledEventInDisabledGroup))
        assertTrue(state.isEventEnabled(disabledEventInEnabledGroup))
        assertEquals(
            setOf(eventInDisabledGroup.id, disabledEventInDisabledGroup.id, disabledEventInEnabledGroup.id),
            listener.enabled.toSet(),
        )
        assertEquals(3, listener.enabled.size)
        assertTrue(listener.disabled.isEmpty())
    }

    @Test
    fun disableAll_disablesGroupsAndEvents_andNotifiesEachEnabledEventOnce() {
        val enabledEvent = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEvent = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = true, events = listOf(enabledEvent, disabledEvent)),
        ))
        val listener = state.withListener()

        state.disableAll()
        state.enableGroup(Identifier(databaseId = 100L))

        assertFalse(state.isEventEnabled(enabledEvent))
        assertFalse(state.isEventEnabled(disabledEvent))
        assertEquals(listOf(enabledEvent.id), listener.disabled)
        assertTrue(listener.enabled.isEmpty())
    }

    @Test
    fun toggleAll_invertsGroupsAndEvents() {
        val enabledEventInDisabledGroup = newEvent(id = 1L, groupId = 100L, enabledOnStart = true)
        val disabledEventInDisabledGroup = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val enabledEventInEnabledGroup = newEvent(id = 3L, groupId = 200L, enabledOnStart = true)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = false,
                events = listOf(enabledEventInDisabledGroup, disabledEventInDisabledGroup)),
            newGroup(id = 200L, enabledOnStart = true, events = listOf(enabledEventInEnabledGroup)),
        ))
        val listener = state.withListener()

        state.toggleAll()

        assertFalse(state.isEventEnabled(enabledEventInDisabledGroup))
        assertTrue(state.isEventEnabled(disabledEventInDisabledGroup))
        assertFalse(state.isEventEnabled(enabledEventInEnabledGroup))
        assertEquals(listOf(disabledEventInDisabledGroup.id), listener.enabled)
        assertEquals(listOf(enabledEventInEnabledGroup.id), listener.disabled)
    }

    // ---- Ordering ----

    @Test
    fun getEvents_orderedByGroupPriorityThenEventPriority() {
        val lowGroupEvent0 = newEvent(id = 1L, groupId = 100L, priority = 0)
        val lowGroupEvent1 = newEvent(id = 2L, groupId = 100L, priority = 1)
        val highGroupEvent0 = newEvent(id = 3L, groupId = 200L, priority = 0)
        val highGroupEvent1 = newEvent(id = 4L, groupId = 200L, priority = 1)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = true, priority = 1, events = listOf(lowGroupEvent1, lowGroupEvent0)),
            newGroup(id = 200L, enabledOnStart = true, priority = 0, events = listOf(highGroupEvent1, highGroupEvent0)),
        ))

        assertEquals(
            listOf(highGroupEvent0, highGroupEvent1, lowGroupEvent0, lowGroupEvent1).map { it.id },
            state.getEvents().map { it.id },
        )
    }

    // ---- Own state notifications ----

    @Test
    fun disableGroup_notifiesGroupToggle_withoutEventToggles() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = true, events = listOf(event))))
        val listener = state.withListener()

        state.disableGroup(Identifier(databaseId = 100L))

        assertEquals(listOf(Identifier(databaseId = 100L) to false), listener.groupToggles)
        assertEquals(emptyList<Pair<Identifier, Boolean>>(), listener.eventToggles)
    }

    @Test
    fun enableEvent_inDisabledGroup_notifiesEventToggle() {
        val event = newEvent(id = 1L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = false, events = listOf(event))))
        val listener = state.withListener()

        state.enableEvent(event.id)

        assertEquals(listOf(event.id to true), listener.eventToggles)
        assertEquals(emptyList<Pair<Identifier, Boolean>>(), listener.groupToggles)
        assertEquals(emptyList<Identifier>(), listener.enabled)
    }

    @Test
    fun enableEvent_alreadyEnabled_doesNotNotifyEventToggle() {
        val event = newEvent(id = 1L, groupId = 100L)
        val state = EventsState(listOf(newGroup(id = 100L, enabledOnStart = true, events = listOf(event))))
        val listener = state.withListener()

        state.enableEvent(event.id)

        assertEquals(emptyList<Pair<Identifier, Boolean>>(), listener.eventToggles)
    }

    @Test
    fun toggleAll_notifiesEachGroupAndEventToggle() {
        val enabledEvent = newEvent(id = 1L, groupId = 100L)
        val disabledEvent = newEvent(id = 2L, groupId = 200L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = true, priority = 0, events = listOf(enabledEvent)),
            newGroup(id = 200L, enabledOnStart = false, priority = 1, events = listOf(disabledEvent)),
        ))
        val listener = state.withListener()

        state.toggleAll()

        assertEquals(
            listOf(Identifier(databaseId = 100L) to false, Identifier(databaseId = 200L) to true),
            listener.groupToggles,
        )
        assertEquals(listOf(enabledEvent.id to false, disabledEvent.id to true), listener.eventToggles)
    }

    @Test
    fun enableAll_notifiesOnlyChangedGroupsAndEvents() {
        val enabledEvent = newEvent(id = 1L, groupId = 100L)
        val disabledEvent = newEvent(id = 2L, groupId = 100L, enabledOnStart = false)
        val state = EventsState(listOf(
            newGroup(id = 100L, enabledOnStart = true, events = listOf(enabledEvent, disabledEvent)),
        ))
        val listener = state.withListener()

        state.enableAll()

        assertEquals(emptyList<Pair<Identifier, Boolean>>(), listener.groupToggles)
        assertEquals(listOf(disabledEvent.id to true), listener.eventToggles)
    }
}
